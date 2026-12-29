package com.fuerza.app.data.assistant

import com.fuerza.app.domain.TargetUnit
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.coroutines.executeAsync

/** Cliente de la Responses API de OpenAI con salida estructurada. */
class OpenAiClient(private val http: OkHttpClient, private val url: HttpUrl) : AssistantClient {
    @Inject constructor(http: OkHttpClient) : this(http, "https://api.openai.com/v1/responses".toHttpUrl())

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun ask(
        apiKey: String,
        instructions: String,
        turns: List<ChatTurn>,
        exerciseIds: List<String>,
    ): AssistantReply = withContext(Dispatchers.IO) {
        val request = try {
            Request.Builder().url(url).header("Authorization", "Bearer $apiKey")
                .post(body(instructions, turns, exerciseIds).toString().toRequestBody("application/json".toMediaType()))
                .build()
        } catch (e: IllegalArgumentException) {
            // OkHttp rechaza encabezados con acentos u otros caracteres no válidos.
            throw AssistantException("La clave de OpenAI tiene caracteres no válidos. Vuelve a pegarla.", e)
        }
        try {
            http.newCall(request).executeAsync().use { response ->
                val text = response.body.string()
                if (!response.isSuccessful) throw AssistantException(errorMessage(response.code, text))
                parse(text)
            }
        } catch (e: IOException) {
            throw AssistantException("No pude conectar con ChatGPT. Revisa tu internet e intenta de nuevo.", e)
        } catch (e: NoSuchElementException) {
            throw AssistantException(BAD_FORMAT, e)
        } catch (e: IllegalArgumentException) { // Incluye SerializationException.
            throw AssistantException(BAD_FORMAT, e)
        }
    }

    private fun parse(text: String): AssistantReply {
        val root = json.parseToJsonElement(text).jsonObject
        if (root.string("status") == "incomplete") {
            throw AssistantException("La respuesta quedó incompleta. Intenta con una petición más corta.")
        }
        val messages = root.getValue("output").jsonArray.map { it.jsonObject }.filter { it.string("type") == "message" }
        // A veces llega antes un mensaje "commentary" con notas del modelo: no es la respuesta.
        val answer = messages.lastOrNull { it.string("phase") == "final_answer" } ?: messages.lastOrNull()
            ?: throw SerializationException("Respuesta sin mensaje")
        val parts = answer.getValue("content").jsonArray.map { it.jsonObject }
        parts.firstOrNull { it.string("type") == "refusal" }?.let {
            throw AssistantException("ChatGPT no quiso responder a esa petición.")
        }
        val output = parts.filter { it.string("type") == "output_text" }.joinToString("") { it.string("text").orEmpty() }
        return json.decodeFromString(output)
    }

    private fun errorMessage(code: Int, text: String): String {
        val error = runCatching { json.parseToJsonElement(text).jsonObject["error"]!!.jsonObject.string("code") }.getOrNull()
        return when {
            code == 401 -> "OpenAI rechazó la clave. Revísala o crea una nueva."
            error == "insufficient_quota" -> "Tu cuenta de OpenAI no tiene saldo. Recárgala e intenta de nuevo."
            code == 429 -> "Hay demasiadas peticiones. Espera un minuto e intenta de nuevo."
            code >= 500 -> "OpenAI tiene problemas en este momento. Intenta más tarde."
            else -> "OpenAI devolvió un error ($code${error?.let { ": $it" }.orEmpty()})."
        }
    }

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    private fun body(instructions: String, turns: List<ChatTurn>, exerciseIds: List<String>) = buildJsonObject {
        put("model", MODEL)
        put("store", false)
        put("instructions", instructions)
        put("max_output_tokens", 12_000)
        putJsonObject("reasoning") { put("effort", "low") }
        putJsonArray("input") {
            turns.forEach {
                addJsonObject {
                    put("role", if (it.fromUser) "user" else "assistant")
                    put("content", it.text)
                }
            }
        }
        putJsonObject("text") {
            putJsonObject("format") {
                put("type", "json_schema")
                put("name", "assistant_reply")
                put("strict", true)
                put("schema", replySchema(exerciseIds))
            }
        }
    }

    private companion object {
        const val MODEL = "gpt-6-luna"
        const val BAD_FORMAT = "ChatGPT respondió en un formato inesperado. Intenta de nuevo."
    }
}

private fun type(name: String) = buildJsonObject { put("type", name) }

private fun enumOf(values: List<String>) = buildJsonObject {
    put("type", "string")
    putJsonArray("enum") { values.forEach { add(it) } }
}

private fun arrayOf(items: JsonElement) = buildJsonObject {
    put("type", "array")
    put("items", items)
}

/** El modo estricto exige que todas las propiedades sean obligatorias. */
private fun objectOf(vararg properties: Pair<String, JsonElement>) = buildJsonObject {
    put("type", "object")
    putJsonObject("properties") { properties.forEach { (name, schema) -> put(name, schema) } }
    putJsonArray("required") { properties.forEach { add(it.first) } }
    put("additionalProperties", false)
}

private fun replySchema(exerciseIds: List<String>) = objectOf(
    "reply" to type("string"),
    "days" to arrayOf(
        objectOf(
            "name" to type("string"),
            "focus" to type("string"),
            "exercises" to arrayOf(
                objectOf(
                    "exerciseId" to enumOf(exerciseIds),
                    "sets" to type("integer"),
                    "min" to type("integer"),
                    "max" to type("integer"),
                    "unit" to enumOf(TargetUnit.entries.map { it.name }),
                    "perSide" to type("boolean"),
                    "restMin" to type("integer"),
                    "restMax" to type("integer"),
                    "note" to type("string"),
                ),
            ),
        ),
    ),
)

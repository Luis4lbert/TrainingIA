package com.fuerza.app

import com.fuerza.app.data.assistant.AssistantException
import com.fuerza.app.data.assistant.ChatTurn
import com.fuerza.app.data.assistant.OpenAiClient
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OpenAiClientTest {
    private val server = MockWebServer()
    private lateinit var client: OpenAiClient

    @Before
    fun setUp() {
        server.start()
        client = OpenAiClient(OkHttpClient(), server.url("/v1/responses"))
    }

    @After
    fun tearDown() = server.close()

    private fun message(phase: String, text: String) =
        """{"type":"message","phase":"$phase","content":[{"type":"output_text","text":${JsonPrimitive(text)}}]}"""

    private fun ask() = runBlocking {
        client.ask("sk-prueba", "reglas", listOf(ChatTurn(true, "hola")), listOf("plank", "leg-press"))
    }

    private fun errorFor(code: Int, body: String): String {
        server.enqueue(MockResponse(code = code, body = body))
        return assertThrows(AssistantException::class.java) { ask() }.message!!
    }

    @Test
    fun `envia la clave y el esquema, y lee solo la respuesta final`() {
        val final = message("final_answer", """{"reply":"Listo","days":[]}""")
        server.enqueue(
            MockResponse(body = """{"status":"completed","output":[{"type":"reasoning"},${message("commentary", "notas")},$final]}"""),
        )
        assertEquals("Listo", ask().reply)

        val request = server.takeRequest()
        assertEquals("Bearer sk-prueba", request.headers["Authorization"])
        val body = Json.parseToJsonElement(request.body!!.utf8()).jsonObject
        assertEquals("gpt-6-luna", body["model"]!!.jsonPrimitive.content)
        assertEquals("false", body["store"]!!.jsonPrimitive.content)
        assertEquals("hola", body["input"]!!.jsonArray.single().jsonObject["content"]!!.jsonPrimitive.content)
        val format = body["text"]!!.jsonObject["format"]!!.jsonObject
        assertEquals("true", format["strict"]!!.jsonPrimitive.content)
        assertTrue("leg-press" in format["schema"].toString())
    }

    @Test
    fun `explica los errores`() {
        assertTrue("clave" in errorFor(401, """{"error":{"code":"invalid_api_key"}}"""))
        assertTrue("saldo" in errorFor(429, """{"error":{"code":"insufficient_quota"}}"""))
        assertTrue("minuto" in errorFor(429, """{"error":{"code":"rate_limit_exceeded"}}"""))
        assertTrue("más tarde" in errorFor(503, "<html>"))
        assertTrue("incompleta" in errorFor(200, """{"status":"incomplete","output":[]}"""))
        assertTrue("inesperado" in errorFor(200, """{"status":"completed","output":[${message("final_answer", "no es json")}]}"""))
        val refusal = """{"type":"message","content":[{"type":"refusal","refusal":"no"}]}"""
        assertTrue("no quiso" in errorFor(200, """{"status":"completed","output":[$refusal]}"""))
    }
}

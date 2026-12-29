package com.fuerza.app.data.assistant

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

interface ApiKeyStore {
    fun read(): String?
    fun save(key: String)
    fun clear()
}

/** Guarda la clave cifrada con una llave de Android Keystore, que nunca sale del teléfono. */
@Singleton
class KeystoreApiKeyStore @Inject constructor(@ApplicationContext context: Context) : ApiKeyStore {
    private val prefs = context.getSharedPreferences("assistant", Context.MODE_PRIVATE)

    override fun read(): String? {
        val (iv, data) = prefs.getString(PREF, null)?.split(":")
            ?.map { Base64.decode(it, Base64.NO_WRAP) } ?: return null
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(data))
        } catch (_: GeneralSecurityException) {
            // Copia restaurada en otro teléfono: la llave no viaja, así que hay que pedir la clave otra vez.
            clear()
            null
        }
    }

    override fun save(key: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val parts = listOf(cipher.iv, cipher.doFinal(key.toByteArray()))
        prefs.edit { putString(PREF, parts.joinToString(":") { Base64.encodeToString(it, Base64.NO_WRAP) }) }
    }

    override fun clear() = prefs.edit { remove(PREF) }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).run {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build(),
            )
            generateKey()
        }
    }

    private companion object {
        const val PREF = "openai_key"
        const val ALIAS = "assistant_key"
        const val PROVIDER = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

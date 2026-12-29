package com.fuerza.app.di

import android.content.Context
import androidx.room.Room
import com.fuerza.app.data.FuerzaDatabase
import com.fuerza.app.data.MIGRATION_1_2
import com.fuerza.app.data.MIGRATION_2_3
import com.fuerza.app.data.assistant.ApiKeyStore
import com.fuerza.app.data.assistant.AssistantClient
import com.fuerza.app.data.assistant.KeystoreApiKeyStore
import com.fuerza.app.data.assistant.OpenAiClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import okhttp3.OkHttpClient

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): FuerzaDatabase =
        Room.databaseBuilder(context, FuerzaDatabase::class.java, "fuerza.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()

    /** El asistente puede tardar bastante cuando arma una rutina completa. */
    @Provides
    @Singleton
    fun http(): OkHttpClient = OkHttpClient.Builder().readTimeout(3, TimeUnit.MINUTES).build()

    @Provides
    fun apiKeys(store: KeystoreApiKeyStore): ApiKeyStore = store

    /** Cambiar de proveedor de IA consiste en devolver aquí otra implementación. */
    @Provides
    fun assistant(client: OpenAiClient): AssistantClient = client
}

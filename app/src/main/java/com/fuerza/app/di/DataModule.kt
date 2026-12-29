package com.fuerza.app.di

import android.content.Context
import androidx.room.Room
import com.fuerza.app.data.FuerzaDatabase
import com.fuerza.app.data.MIGRATION_1_2
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): FuerzaDatabase =
        Room.databaseBuilder(context, FuerzaDatabase::class.java, "fuerza.db").addMigrations(MIGRATION_1_2).build()
}

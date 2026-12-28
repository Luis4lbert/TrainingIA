package com.fuerza.app.di

import android.content.Context
import androidx.room.Room
import com.fuerza.app.data.FuerzaDatabase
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
        Room.databaseBuilder(context, FuerzaDatabase::class.java, "fuerza.db").build()
}

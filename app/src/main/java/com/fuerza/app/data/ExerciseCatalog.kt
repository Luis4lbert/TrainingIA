package com.fuerza.app.data

import android.content.Context
import com.fuerza.app.domain.Exercise
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json

/** Catálogo de solo lectura incluido en la app. */
@Singleton
class ExerciseCatalog @Inject constructor(@ApplicationContext private val context: Context) {
    private val byId: Map<String, Exercise> by lazy {
        val text = context.assets.open("exercises.json").bufferedReader().use { it.readText() }
        Json.decodeFromString<List<Exercise>>(text).associateBy { it.id }
    }

    val all: Collection<Exercise> get() = byId.values

    fun find(id: String): Exercise? = byId[id]

    fun require(id: String): Exercise = byId[id] ?: error("Ejercicio fuera del catálogo: $id")
}

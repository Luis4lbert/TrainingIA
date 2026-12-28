package com.fuerza.app.ui.components

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Lado del lienzo original de las ilustraciones. */
private const val ART_SIZE = 512f

private fun loadFrames(context: Context, exerciseId: String): List<Path> =
    context.assets.open("art/$exerciseId.txt").bufferedReader().useLines { lines ->
        lines.filter { it.isNotBlank() }
            .map { PathParser().parsePathString(it).toPath().apply { fillType = PathFillType.EvenOdd } }
            .toList()
    }

/** Ilustración del ejercicio. Si [animated], alterna entre la posición inicial y la final. */
@Composable
fun ExerciseArt(exerciseId: String, description: String, animated: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val frames by produceState(emptyList<Path>(), exerciseId) {
        value = withContext(Dispatchers.Default) { loadFrames(context, exerciseId) }
    }
    var frame by remember(exerciseId) { mutableIntStateOf(0) }
    if (animated) {
        LaunchedEffect(exerciseId) {
            while (true) {
                delay(1_000)
                frame = 1 - frame
            }
        }
    }
    val color = MaterialTheme.colorScheme.onSurface
    Canvas(modifier.semantics { contentDescription = description }) {
        val path = frames.getOrNull(frame) ?: return@Canvas
        val factor = size.minDimension / ART_SIZE
        val left = (size.width - size.minDimension) / 2
        val top = (size.height - size.minDimension) / 2
        drawContext.canvas.save()
        drawContext.canvas.translate(left, top)
        scale(factor, pivot = Offset.Zero) { drawPath(path, color) }
        drawContext.canvas.restore()
    }
}

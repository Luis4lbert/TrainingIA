package com.fuerza.app

import com.fuerza.app.domain.WeekType
import com.fuerza.app.domain.WorkoutDay
import com.fuerza.app.domain.adjustedSets
import com.fuerza.app.domain.nextDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DomainTest {
    @Test
    fun `la semana ajusta las series`() {
        assertEquals(3, adjustedSets(3, WeekType.LOAD))
        assertEquals(2, adjustedSets(3, WeekType.DELOAD))
        assertEquals(2, adjustedSets(4, WeekType.TAPER))
        assertEquals(1, adjustedSets(1, WeekType.TAPER))
        assertEquals(0, adjustedSets(3, WeekType.RACE))
    }

    @Test
    fun `el siguiente dia rota y empieza por el primero`() {
        val days = listOf(3L to 2, 1L to 0, 2L to 1).map { (id, position) -> WorkoutDay(id, position, "", "", 5) }
        assertEquals(1L, nextDay(days, null)?.id)
        assertEquals(2L, nextDay(days, 1)?.id)
        assertEquals(1L, nextDay(days, 3)?.id)
        assertNull(nextDay(emptyList(), 1))
    }
}

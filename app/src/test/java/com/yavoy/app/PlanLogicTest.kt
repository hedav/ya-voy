package com.yavoy.app

import com.yavoy.app.data.AppData
import com.yavoy.app.data.PlanContent
import com.yavoy.app.data.PlanLogic
import com.yavoy.app.data.TaskKind
import com.yavoy.app.data.ThoughtRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanLogicTest {
    private val start = 20_000L

    @Test fun dayAndWeek() {
        assertEquals(1, PlanLogic.planDay(start, start))
        assertEquals(8, PlanLogic.planDay(start, start + 7))
        assertEquals(1, PlanLogic.week(7))
        assertEquals(2, PlanLogic.week(8))
        assertEquals(4, PlanLogic.week(28))
        assertEquals(4, PlanLogic.week(40))
    }

    @Test fun todayTaskSkipsDoneAndEndsAfterMonth() {
        val d = AppData(startEpochDay = start, done = setOf("w1_patron"))
        assertEquals("w1_registro", PlanLogic.todayTask(d, 1)?.id)
        val all = d.copy(done = d.done + "w1_registro:1" + "w1_noche:1")
        assertNull(PlanLogic.todayTask(all, 1))
        assertNull(PlanLogic.todayTask(d, 29))
    }

    @Test fun pastOneOffTasksAreOptionalNotLate() {
        val d = AppData(startEpochDay = start)
        val ganancia = PlanContent.task("w2_ganancia")!!
        assertTrue(PlanLogic.isOptionalPast(d, ganancia, 10))
        assertFalse(PlanLogic.isOptionalPast(d, ganancia, 8))
    }

    @Test fun recordAutoCompletesDailyTasks() {
        val d = AppData(startEpochDay = start)
        val noDist = PlanLogic.autoComplete(d, 9, TaskKind.RECORD, ThoughtRecord(1, start))
        assertTrue("w2_registro:9" in noDist)
        assertFalse("w2_distorsion:9" in noDist)
        val withDist = PlanLogic.autoComplete(d, 9, TaskKind.RECORD, ThoughtRecord(1, start, distortions = listOf("todo_nada")))
        assertTrue("w2_distorsion:9" in withDist)
    }

    @Test fun practicedCountsOnlyThisMonth() {
        val d = AppData(startEpochDay = start, practiced = setOf(start - 1, start, start + 3, start + 27, start + 28))
        assertEquals(3, PlanLogic.practicedInPlan(d))
    }

    @Test fun topCountsGroupsIgnoringCase() {
        val top = PlanLogic.topCounts(listOf("Ansiedad", "ansiedad.", "Miedo"))
        assertEquals("Ansiedad" to 2, top.first())
    }
}

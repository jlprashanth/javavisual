package com.javavisual.lesson

import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.ProgramFrame
import com.javavisual.trace.LanguageId
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Limits
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunResult
import com.javavisual.trace.WriteMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgramsTest {
    private val programs = Programs(TestLessons.registry)
    private val example = TestLessons.example

    @Test
    fun aBodyProgramStartsOnLineThree() {
        val assembled = programs.assemble(LanguageId.JAVA, example.watch[0].program)
        assertEquals(3, assembled.editableFromLine)
        assertEquals(7, assembled.editableLineCount)
        assertEquals("        int n = 3;", assembled.source.split('\n')[2])
    }

    @Test
    fun aTestPutsItsGivenLinesBeforeTheCode() {
        val write = example.write
        val assembled = programs.assemble(LanguageId.JAVA, WriteMode.BODY, write.solution, write.tests[0])
        val lines = assembled.source.split('\n')
        assertEquals("        int n = 3;", lines[2])
        assertEquals("        for (int i = 1; i <= n; i++) {", lines[3])
        assertEquals(4, assembled.editableFromLine)
    }

    @Test
    fun theSameProgramIsRunOnce() {
        val source = programs.assemble(LanguageId.JAVA, example.watch[0].program).source
        val first = programs.run(LanguageId.JAVA, source)
        assertTrue(first is RunResult.Ran)
        assertSame(first, programs.run(LanguageId.JAVA, source))
        // Other limits are another run.
        assertNotSame(first, programs.run(LanguageId.JAVA, source, Limits(maxSteps = 10)))
    }

    @Test
    fun aLessonProgramIsStoppedAfterTwoHundredSteps() {
        val endless = Program(ProgramFrame.BODY, listOf("int i = 1;", "while (i <= 3) {", "}"))
        val ran = programs.run(LanguageId.JAVA, endless) as RunResult.Ran
        assertEquals(Outcome.LimitHit(LimitKind.STEPS), ran.trace.outcome)
        assertEquals(200, ran.trace.steps.size)
    }

    @Test
    fun detailHashTurnsOnHashSteps() {
        assertTrue(Programs.optionsFor(listOf("hash")).hashSteps)
        assertFalse(Programs.optionsFor(emptyList()).hashSteps)
    }
}

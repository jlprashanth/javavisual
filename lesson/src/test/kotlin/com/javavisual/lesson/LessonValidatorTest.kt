package com.javavisual.lesson

import com.javavisual.lesson.validate.LessonValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Each rule of LESSON_FORMAT section 11 is broken once, by changing one thing in the text of
 * a real lesson file, and the validator must name that rule.
 */
class LessonValidatorTest {
    private val validator = LessonValidator(TestLessons.programs)
    private val exampleText = TestLessons.lessonText(TestLessons.EXAMPLE_ID)!!
    private val day24Text = TestLessons.devLessonText(TestLessons.DAY24_ID)!!

    private fun validate(
        example: String? = exampleText,
        day24: String? = day24Text,
        course: String = TestLessons.devCourseText,
        generic: String? = TestLessons.genericText,
    ): List<LessonValidator.Problem> = validator.validate(
        course,
        { id ->
            when (id) {
                TestLessons.EXAMPLE_ID -> example
                TestLessons.DAY24_ID -> day24
                else -> null
            }
        },
        generic,
    ).problems

    /** The text with the first [from] replaced by [to]. The text must hold [from]. */
    private fun String.with(from: String, to: String): String {
        val at = indexOf(from)
        check(at >= 0) { "the file does not hold: $from" }
        return substring(0, at) + to + substring(at + from.length)
    }

    private fun rules(problems: List<LessonValidator.Problem>): List<String> = problems.map { it.rule }.distinct().sorted()

    /** Changing the example lesson this way breaks exactly [rule]. */
    private fun exampleBreaks(rule: String, from: String, to: String): List<LessonValidator.Problem> {
        val problems = validate(example = exampleText.with(from, to))
        assertEquals(problems.joinToString("\n"), listOf(rule), rules(problems))
        assertTrue(problems.all { it.where.startsWith("java-s02-l15.json") })
        return problems
    }

    @Test
    fun theRealFilesHaveNoProblems() {
        val result = validator.validate(TestLessons.devCourseText, TestLessons::devLessonText, TestLessons.genericText)
        assertEquals(emptyList<LessonValidator.Problem>(), result.problems)
        // Every program that ran is handed on for the comparison with the JDK.
        assertTrue(result.programs.any { it.where == "java-s02-l15.json w1" })
        assertTrue(result.programs.any { it.where == "java-s02-l15.json fix.code test f1" })
        assertTrue(result.programs.any { it.where == "java-s02-l15.json write mutant prints-i test t5" })
    }

    // ---- Structure ----

    @Test
    fun v01TheFileMustParseAndMatchTheCourse() {
        exampleBreaks("V01", "\"minutes\": 25,", "\"minutes\": 25, \"minuets\": 25,")
        exampleBreaks("V01", "\"id\": \"java-s02-l15\"", "\"id\": \"java-s02-l16\"")
        exampleBreaks("V01", "\"schema\": 1", "\"schema\": 2")
        exampleBreaks("V01", "\"stage\": 2", "\"stage\": 3")
        assertEquals(listOf("V01"), rules(validate(example = null)))
        assertEquals(listOf("V01"), rules(validate(example = exampleText.with("\"language\": \"java\"", "\"language\": \"typescript\""))))

        val course = validate(course = "{ \"schema\": 1 }")
        assertEquals("V01", course.single().rule)
        assertEquals("course.json", course.single().where)
    }

    @Test
    fun v02DaysGoUp() {
        val problems = exampleBreaks("V02", "\"day\": 27", "\"day\": 24")
        assertTrue(problems.single().message, "24" in problems.single().message)
    }

    /** A body program may have 30 lines (15 until M20) and no more; the first Watch program of the example is padded. */
    @Test
    fun v03ABodyProgramHasAtMostThirtyLines() {
        fun padded(extra: Int): String {
            val start = exampleText.indexOf("\"code\": [")
            val end = exampleText.indexOf("]", start)
            val pad = (1..extra).joinToString(",\n") { "          \"int pad$it = 0;\"" }
            return exampleText.substring(0, end).trimEnd() + ",\n" + pad + "\n        " + exampleText.substring(end)
        }
        val seven = 7
        assertEquals(emptyList<LessonValidator.Problem>(), validate(example = padded(30 - seven)))
        val problems = validate(example = padded(31 - seven))
        assertEquals(problems.joinToString("\n"), listOf("V03"), rules(problems))
    }

    @Test
    fun v03CountsAndLengths() {
        exampleBreaks("V03", "\"minutes\": 25", "\"minutes\": 45")
        exampleBreaks("V03", "The inner limit can be the outer counter", "The inner limit can be the outer counter, and that is how triangles are made")
        // A hit of 0 is no hit, and it matches no step either.
        assertEquals(listOf("V03", "V20"), rules(validate(example = exampleText.with("\"hit\": 4 }", "\"hit\": 0 }"))))
        val noSuchEvent = exampleText.with("{ \"line\": 5, \"event\": \"Condition\", \"hit\": 4 }", "{ \"line\": 5, \"event\": \"Check\", \"hit\": 4 }")
        assertEquals(listOf("V03", "V20"), rules(validate(example = noSuchEvent)))
        exampleBreaks("V03", "\"ask\": { \"kind\": \"count\", \"line\": 6 }", "\"ask\": { \"kind\": \"count\" }")
        exampleBreaks("V03", "\"rows\": { \"line\": 6 }", "\"rows\": { \"line\": 6, \"hit\": 2 }")
        exampleBreaks("V03", "{ \"id\": \"f1\", \"given\": [\"int n = 4;\"] }", "{ \"id\": \"f1\", \"given\": [\"int n = 4;\"], \"driver\": [\"int m = 1;\"] }")
        // One takeaway is not enough.
        val oneTakeaway = exampleText
            .with("\"The outer loop picks the row. The inner loop does that row's work.\",", "")
            .with("\"j <= n: every row is the same length. j <= i: row i has length i.\",", "")
        assertEquals(listOf("V03"), rules(validate(example = oneTakeaway)))
        // A grid item cannot be a warm-up.
        val gridWarmup = exampleText.with("\"review\": \"w2\",\n      \"warmupOk\": false", "\"review\": \"w2\",\n      \"warmupOk\": true")
        assertEquals(listOf("V03"), rules(validate(example = gridWarmup)))
    }

    @Test
    fun v04IdsAreUnique() {
        val problems = validate(example = exampleText.with("\"id\": \"t2\"", "\"id\": \"t1\""))
        assertEquals(listOf("V04"), rules(problems))
        assertTrue(problems.single().message, "write.tests" in problems.single().message)
    }

    @Test
    fun v05TheWarmupNamesAnEarlierItemThatAllowsIt() {
        val warmup = "\"warmup\": { \"lesson\": \"java-s02-l12\", \"item\": \"p1\" },"
        exampleBreaks("V05", warmup, "\"warmup\": { \"lesson\": \"java-s02-l12\", \"item\": \"p9\" },")
        exampleBreaks("V05", warmup, "\"warmup\": { \"lesson\": \"java-s02-l15\", \"item\": \"p1\" },")
        exampleBreaks("V05", warmup, "")

        // The item must have warmupOk: true.
        val notAllowed = validate(day24 = day24Text.with("\"review\": \"w1\",\n      \"warmupOk\": true", "\"review\": \"w1\",\n      \"warmupOk\": false"))
        assertEquals(listOf("V05"), rules(notAllowed))
        assertEquals("java-s02-l15.json", notAllowed.single().where)

        // The first lesson of the course has nothing earlier to name.
        val first = validate(day24 = day24Text.with("\"minutes\": 25,", "\"minutes\": 25, $warmup"))
        assertEquals(listOf("V05"), rules(first))
        assertEquals("java-s02-l12.json", first.single().where)
    }

    @Test
    fun v06ReviewNamesAWatchSegment() {
        val problems = exampleBreaks("V06", "\"review\": \"w3\"", "\"review\": \"w9\"")
        assertEquals("java-s02-l15.json p2", problems.single().where)
    }

    // ---- Programs ----

    @Test
    fun v10EveryProgramMustBeAccepted() {
        val syntax = exampleBreaks("V10", "\"int n = 3;\",", "\"int n = 3\",")
        assertEquals("java-s02-l15.json w1", syntax.single().where)
        assertTrue(syntax.single().message, "Missing ';'" in syntax.single().message)

        // A mutant that does not compile.
        val mutant = exampleBreaks("V10", "\"find\": \"print(j +\", \"replace\": \"print(i +\"", "\"find\": \"print(j +\", \"replace\": \"print(k +\"")
        assertEquals(5, mutant.size)
        assertTrue(mutant.all { it.where.startsWith("java-s02-l15.json write mutant prints-i test ") })
    }

    @Test
    fun v11AProgramEndsTheWayItSays() {
        exampleBreaks("V11", "\"frame\": \"body\",", "\"frame\": \"body\", \"ends\": \"crash:ArithmeticException\",")
        exampleBreaks("V11", "\"frame\": \"body\",", "\"frame\": \"body\", \"ends\": \"limit\",")
    }

    @Test
    fun v12AProgramTakesAtMostTwoHundredSteps() {
        // A 9 by 9 square.
        val problems = validate(example = exampleText.with("\"int n = 3;\",", "\"int n = 9;\","))
        assertTrue(problems.joinToString("\n"), problems.any { it.rule == "V12" && it.where == "java-s02-l15.json w1" })
        assertTrue(problems.none { it.rule == "V11" })
    }

    // ---- References into traces ----

    @Test
    fun v20AStepRefMustMatchEnoughSteps() {
        val problems = exampleBreaks("V20", "\"hit\": 4 }", "\"hit\": 40 }")
        assertEquals("java-s02-l15.json w1", problems.single().where)
        assertTrue(problems.single().message, "12 steps" in problems.single().message)
        exampleBreaks("V20", "\"replay\": { \"line\": 5, \"hit\": 3 }", "\"replay\": { \"line\": 6, \"hit\": 3 }")
    }

    @Test
    fun v21AVizSpecMustFitTheProgram() {
        // Line 3 is "int n = 3;", not a loop.
        exampleBreaks("V21", "{ \"type\": \"counterGrid\", \"outerLine\": 4, \"innerLine\": 5 }", "{ \"type\": \"counterGrid\", \"outerLine\": 3, \"innerLine\": 5 }")
        exampleBreaks("V21", "\"columns\": [\"i\", \"j\", \"count\"] }", "\"columns\": [\"i\", \"j\", \"total\"] }")
        // The views of the fix phase are checked on the buggy code with its first test.
        val fix = exampleBreaks(
            "V21",
            "\"bugWhy\": \"j started at i and ran up to n, so the rows got shorter. Start j at 1 and stop it at i.\",\n    \"viz\": [\n      { \"type\": \"counterGrid\", \"outerLine\": 4, \"innerLine\": 5 },",
            "\"bugWhy\": \"j started at i and ran up to n, so the rows got shorter. Start j at 1 and stop it at i.\",\n    \"viz\": [\n      { \"type\": \"counterGrid\", \"outerLine\": 4, \"innerLine\": 6 },",
        )
        assertEquals("java-s02-l15.json fix", fix.single().where)
    }

    @Test
    fun v22TheTableMustBeShortAndMostlyBlank() {
        // Line 9 runs once: one row.
        exampleBreaks("V22", "\"rows\": { \"line\": 6 }", "\"rows\": { \"line\": 9 }")
        exampleBreaks("V22", "\"given\": [ [0, 0], [0, 1], [0, 2] ]", "\"given\": [ [0, 0], [0, 1], [0, 3] ]")
        exampleBreaks("V22", "\"given\": [ [0, 0], [0, 1], [0, 2] ]", "\"given\": [ [0,0],[0,1],[0,2],[1,0],[1,1],[1,2],[2,0],[2,1],[2,2],[3,0] ]")
        // j cannot be seen on line 4, where the outer loop checks i.
        exampleBreaks("V22", "\"rows\": { \"line\": 6 }", "\"rows\": { \"line\": 4, \"event\": \"Assign\" }")
    }

    // ---- Answers ----

    @Test
    fun v30AWrongAnswerMustBeWrong() {
        // The acceptance check of the milestone: the first wrong answer of p1 becomes the right one.
        val problems = exampleBreaks("V30", "\"answer\": \"1\\n12\\n123\"", "\"answer\": \"1\\n22\\n333\"")
        assertEquals("java-s02-l15.json p1", problems.single().where)
        assertTrue(problems.single().toString(), problems.single().toString().startsWith("V30 "))
        // Also when it differs only in what is not compared.
        exampleBreaks("V30", "\"answer\": \"1\\n12\\n123\"", "\"answer\": \"1 \\n22\\n333\\n\"")
        exampleBreaks("V30", "\"answer\": \"16\"", "\"answer\": \" 10\"")
    }

    @Test
    fun v31ACountedLineMustRun() {
        exampleBreaks("V31", "\"ask\": { \"kind\": \"count\", \"line\": 6 }", "\"ask\": { \"kind\": \"count\", \"line\": 1 }")
    }

    @Test
    fun v31ATextAnswerIsOneLine() {
        exampleBreaks("V31", "\"input\": \"grid\"", "\"input\": \"text\"")
    }

    @Test
    fun v32TheBugIsOneOrTwoLinesAndShows() {
        // The buggy line already fixed: no line differs, and nothing fails.
        val same = exampleBreaks("V32", "\"    for (int j = i; j <= n; j++) {\"", "\"    for (int j = 1; j <= i; j++) {\"")
        assertEquals(2, same.size)
        // Three lines changed.
        val three = exampleText
            .with("\"    for (int j = i; j <= n; j++) {\",\n      \"        System.out.print(\\\"*\\\");\"", "\"    for (int j = i; j <= n; j++) {\",\n      \"        System.out.print(\\\"#\\\");\"")
            .with("\"for (int i = 1; i <= n; i++) {\",\n      \"    for (int j = i; j <= n; j++) {\"", "\"for (int i = 0; i <= n; i++) {\",\n      \"    for (int j = i; j <= n; j++) {\"")
        val problems = validate(example = three)
        assertEquals(problems.joinToString("\n"), listOf("V32"), rules(problems))
        assertTrue(problems.single().message, "3 lines" in problems.single().message)
    }

    @Test
    fun v33TheTestsOfTheProblem() {
        exampleBreaks("V33", "\"given\": [\"int n = 3;\"], \"example\": true }", "\"given\": [\"int n = 3;\"] }")
        exampleBreaks("V33", "\"given\": [\"int n = 5;\"] }", "\"given\": [\"int n = 5;\"], \"example\": true }")
        // Three tests have an edge label; with one of them there are too few.
        val oneEdge = exampleText.with(", \"edge\": \"zero rows prints nothing\"", "").with(", \"edge\": \"two-digit numbers\"", "")
        assertEquals(listOf("V33"), rules(validate(example = oneEdge)))
        assertEquals(emptyList<String>(), rules(validate(example = exampleText.with(", \"edge\": \"two-digit numbers\"", ""))))
    }

    @Test
    fun v34MutantsFitFailAndDiffer() {
        val noFit = exampleBreaks("V34", "\"line\": 2, \"find\": \"j <= i\", \"replace\": \"j <= n\",", "\"line\": 2, \"find\": \"j <= q\", \"replace\": \"j <= n\",")
        assertEquals("java-s02-l15.json write mutant inner-limit-n", noFit.single().where)
        // The same program written another way passes every test.
        val passes = exampleBreaks("V34", "\"line\": 2, \"find\": \"j <= i\", \"replace\": \"j <= n\",", "\"line\": 2, \"find\": \"j <= i\", \"replace\": \"i >= j\",")
        assertTrue(passes.single().message, "passes every test" in passes.single().message)
        // Two mutants with the same mistake.
        val twins = exampleBreaks("V34", "\"line\": 2, \"find\": \"j <= i\", \"replace\": \"j < i\",", "\"line\": 2, \"find\": \"j <= i\", \"replace\": \"j <= n\",")
        assertEquals("java-s02-l15.json write mutant inner-stops-early", twins.single().where)
        assertTrue(twins.single().message, "inner-limit-n" in twins.single().message)
    }

    /** Changing the second edit of Day 24's `limits-swapped` this way breaks exactly V34, once. */
    private fun secondEditBreaks(to: String): LessonValidator.Problem {
        val also = "\"also\": { \"line\": 2, \"find\": \"j <= cols\", \"replace\": \"j <= rows\" }"
        val problems = validate(day24 = day24Text.with(also, to))
        assertEquals(problems.joinToString("\n"), listOf("V34"), rules(problems))
        assertEquals("java-s02-l12.json write mutant limits-swapped", problems.single().where)
        return problems.single()
    }

    @Test
    fun v34TheSecondEditOfAMutantFitsTooAndIsOnAnotherLine() {
        val noFit = secondEditBreaks("\"also\": { \"line\": 2, \"find\": \"j <= rows\", \"replace\": \"j <= cols\" }")
        assertTrue(noFit.message, noFit.message.startsWith("also: find must occur exactly once on line 2"))
        val twice = secondEditBreaks("\"also\": { \"line\": 2, \"find\": \"j\", \"replace\": \"k\" }")
        assertTrue(twice.message, twice.message.startsWith("also: find must occur exactly once on line 2"))
        val noLine = secondEditBreaks("\"also\": { \"line\": 9, \"find\": \"j <= cols\", \"replace\": \"j <= rows\" }")
        assertTrue(noLine.message, "line 9" in noLine.message)
        val sameLine = secondEditBreaks("\"also\": { \"line\": 1, \"find\": \"int i\", \"replace\": \"int k\" }")
        assertTrue(sameLine.message, "another line" in sameLine.message)
        // Without its second edit the mutant is the one-line mutant that is already there:
        // a two-line mutant must differ from the others like any other.
        val twin = secondEditBreaks("\"also\": null")
        assertTrue(twin.message, "outer-uses-cols" in twin.message)
    }

    @Test
    fun v35TheHeadersAPromptMustNotGiveAway() {
        val solution = listOf(
            "static boolean isPrime(int n) {",
            "    if (n < 2) {",
            "        return false;",
            "    }",
            "    for (int d = 2; d * d <= n; d++) {",
            "        if (n % d == 0) { return false; }",
            "    }",
            "    return true;",
            "}",
            "",
            "public static int next(int n)",
            "{",
            "    while (!isPrime(n)) {",
            "        n++;",
            "    }",
            "    return n;",
            "}",
        )
        assertEquals(listOf("static boolean isPrime(int n)"), LessonValidator.methodHeaders(solution))
    }

    @Test
    fun v36TheInputsOfAFileProblemAreDeclaredInMain() {
        val solution = listOf(
            "public class Main {",
            "    static int limit = 9;",
            "    public static void main(String[] args) {",
            "        int n = 5;",
            "        String name = \"Ada\";",
            "        final double rate = 0.5;",
            "        int later;",
            "        later = 3;",
            "        for (int i = 0; i < n; i++) {",
            "            int inside = i;",
            "        }",
            "        boolean same = n == 5;",
            "    }",
            "    static void other() {",
            "        int elsewhere = 1;",
            "    }",
            "}",
        )
        assertEquals(setOf("n", "name", "rate", "same"), LessonValidator.declaredInMain(solution))
    }

    /** T17: a TypeScript file's inputs are the top-level const and let declarations with a value (the ones the runtime's overrides reach). */
    @Test
    fun declaredAtTopLevelFindsTheConstAndLetNamesOutsideEveryBlock() {
        val solution = listOf(
            "const steps = [\"open\", \"f{ill\"];",
            "let broken: string = \"\";",
            "const [a, b] = [1, 2];",
            "let later;",
            "const f = (n: number) => n + 1;",
            "const total = 0,",
            "const list: number[] = [",
            "  1,",
            "  2,",
            "];",
            "async function run(): Promise<void> {",
            "  const inside = 1;",
            "  let alsoInside = 2;",
            "}",
            "if (true) {",
            "  const hidden = 3;",
            "}",
            "const same = steps.length === 2;",
        )
        assertEquals(setOf("steps", "broken", "f", "total", "list", "same"), LessonValidator.declaredAtTopLevel(solution))
    }

    @Test
    fun changedLinesCountsAChangeOnce() {
        val code = listOf("a", "b", "c", "d")
        assertEquals(0, LessonValidator.changedLines(code, code))
        assertEquals(1, LessonValidator.changedLines(code, listOf("a", "x", "c", "d")))
        assertEquals(1, LessonValidator.changedLines(code, listOf("a", "c", "d")))
        assertEquals(1, LessonValidator.changedLines(code, listOf("a", "b", "x", "c", "d")))
        assertEquals(2, LessonValidator.changedLines(code, listOf("x", "b", "c", "y")))
        // One line removed and another changed: the bug of Day 24.
        assertEquals(2, LessonValidator.changedLines(TestLessons.day24.fix.code, TestLessons.day24.fix.fixed))
        assertEquals(1, LessonValidator.changedLines(TestLessons.example.fix.code, TestLessons.example.fix.fixed))
    }

    // ---- Generic feedback ----

    @Test
    fun v40TheGenericFileHoldsExactlyTheRulesOfTheDocument() {
        val text = TestLessons.genericText
        fun broken(from: String, to: String): List<LessonValidator.Problem> {
            val problems = validate(generic = text.with(from, to))
            assertEquals(problems.joinToString("\n"), listOf("V40"), rules(problems))
            assertTrue(problems.all { it.where == "generic_java.json" })
            return problems
        }
        // The file is read strictly too.
        assertTrue("extra" in broken("\"id\": \"case-only\"", "\"id\": \"case-only\", \"extra\": 1").single().message)
        val renamed = broken("\"id\": \"case-only\"", "\"id\": \"letters-only\"")
        assertEquals(2, renamed.size)
        assertTrue(renamed.any { "letters-only is not an id" in it.message })
        assertTrue(renamed.any { "case-only is missing" in it.message })
        assertTrue("{cond}" in broken("{condition} never", "{cond} never").single().message)
        assertTrue("limit is 160" in broken("Nothing in the loop changes it.", "Nothing in the loop changes it. ".repeat(6)).single().message)
        assertTrue("twice" in broken("\"id\": \"case-only\"", "\"id\": \"spacing-only\"").first().message)
        assertEquals("V40", validate(generic = null).single().rule)
        assertEquals("V40", validate(generic = "{}").single().rule)
    }
}

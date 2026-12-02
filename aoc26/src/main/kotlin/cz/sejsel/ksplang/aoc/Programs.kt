package cz.sejsel.ksplang.aoc

import cz.sejsel.ksplang.aoc.days.pure.*
import cz.sejsel.ksplang.benchmarks.Benchmarks
import cz.sejsel.ksplang.benchmarks.ProgramList
import cz.sejsel.ksplang.benchmarks.RustBenchmark
import cz.sejsel.ksplang.benchmarks.measuredLazy
import cz.sejsel.ksplang.benchmarks.MeasuredLazy
import cz.sejsel.ksplang.benchmarks.rust.RustKsplangRunner
import cz.sejsel.ksplang.builder.KsplangBuilder
import java.io.File
import kotlin.reflect.KProperty

@Suppress("unused")
object Programs : ProgramList {
    private val builder = KsplangBuilder()

    /*
    val day1Part1 = AoCBenchmarkProgram(
        name = "Day 1 - part 1",
        lazyProgram = measuredLazy { builder.build(day1(false)) },
        inputStack = loadNumericInput(1),
        expectedResult = listOf(125968030),
        runs = 3,
        ksplangFilename = "1-1.ksplang",
        sourceFilenames = mapOf("gen" to "src/main/kotlin/cz/sejsel/ksplang/aoc/days/pure/Day1.kt"),
    )
    val day1Part2 = AoCBenchmarkProgram(
        name = "Day 1 - part 2",
        lazyProgram = measuredLazy { builder.build(day1(true)) },
        inputStack = loadNumericInput(1),
        expectedResult = listOf(40129375),
        runs = 3,
        ksplangFilename = "1-2.ksplang",
        sourceFilenames = mapOf("gen" to "src/main/kotlin/cz/sejsel/ksplang/aoc/days/pure/Day1.kt"),
    )
     */
    val day2Part1 = AoCBenchmarkProgram(
        name = "Day 2 - part 1",
        lazyProgram = measuredLazy { builder.build(day2Part1()) },
        inputStack = loadTextInput(2),
        expectedResult = listOf(3937),
        runs = 3,
        ksplangFilename = "2-1.ksplang",
        sourceFilenames = mapOf("gen" to "src/main/kotlin/cz/sejsel/ksplang/aoc/days/pure/Day2.kt"),
    )
    val day2Part2 = AoCBenchmarkProgram(
        name = "Day 2 - part 2",
        lazyProgram = measuredLazy { builder.build(day2Part2()) },
        inputStack = loadTextInput(2),
        expectedResult = listOf(6397),
        runs = 3,
        ksplangFilename = "2-2.ksplang",
        sourceFilenames = mapOf("gen" to "src/main/kotlin/cz/sejsel/ksplang/aoc/days/pure/Day2.kt"),
    )

    private fun loadInput(day: Int) = File("aoc26/inputs/$day.txt").readText()

    private fun loadNumericInput(day: Int) = loadInput(day).split("\\s+".toRegex()).filter { it.isNotBlank() }
        .map { it.toLong() }

    private fun loadTextInput(day: Int) = File("aoc26/inputs/$day.txt").readText().map { it.code.toLong() }


    fun allAoCPrograms(): List<AoCBenchmarkProgram> =
        Programs::class.members
            .filterIsInstance<KProperty<*>>()
            .filter { it.returnType.classifier == AoCBenchmarkProgram::class }
            .map { it.getter.call(this) as AoCBenchmarkProgram }

    override fun allPrograms() = allAoCPrograms().map { it.toBenchmarkProgram() }
}

class AoC26Solutions(override val runner: RustKsplangRunner) : Benchmarks {
    override val allBenchmarks = Programs.allAoCPrograms().map { it.toRustBenchmark() }
}

data class AoCBenchmarkProgram(
    val name: String,
    val lazyProgram: MeasuredLazy<String>,
    val inputStack: List<Long>,
    val expectedResult: List<Long>?,
    val runs: Int,
    val ksplangFilename: String,
    val sourceFilenames: Map<String, String>
) {
    fun toBenchmarkProgram() = cz.sejsel.ksplang.benchmarks.BenchmarkProgram(
        name = name,
        lazyProgram = lazyProgram,
        inputStack = inputStack,
        expectedResult = expectedResult
    )

    fun toRustBenchmark() = RustBenchmark(
        program = toBenchmarkProgram(),
        runs = runs
    )
}


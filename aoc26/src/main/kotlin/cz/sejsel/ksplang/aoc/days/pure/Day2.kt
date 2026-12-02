package cz.sejsel.ksplang.aoc.days.pure

import cz.sejsel.ksplang.builder.KsplangBuilder
import cz.sejsel.ksplang.dsl.core.Block
import cz.sejsel.ksplang.dsl.core.ComplexBlock
import cz.sejsel.ksplang.dsl.core.buildComplexFunction
import cz.sejsel.ksplang.dsl.core.doWhileNonZero
import cz.sejsel.ksplang.dsl.core.ifZero
import cz.sejsel.ksplang.dsl.core.otherwise
import cz.sejsel.ksplang.std.*
import cz.sejsel.ksplang.std.add
import cz.sejsel.ksplang.std.push
import cz.sejsel.ksplang.std.swap2
import java.io.File

// Day 2
// https://adventofcode.com/2026/day/2
fun main() {
    val builder = KsplangBuilder()
    val program = builder.buildAnnotated(day2())
    File("aoc26/ksplang/2-1.ksplang").writeText(program.toRunnableProgram())
    File("aoc26/ksplang/2-1.ksplang.json").writeText(program.toAnnotatedTreeJson())
    println("Generated program for day 2 part 1")
    //val program2 = builder.buildAnnotated(day2Part1())
    //File("aoc26/ksplang/2-2.ksplang").writeText(program2.toRunnableProgram())
    //File("aoc26/ksplang/2-2.ksplang.json").writeText(program2.toAnnotatedTreeJson())
    //println("Generated program for day 2 part 2")
}

/**
 *  Text input, numeric output
 */
fun day2() = buildComplexFunction("day2") {
}
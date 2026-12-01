package cz.sejsel.ksplang.aoc.days.pure

import cz.sejsel.ksplang.builder.KsplangBuilder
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

// Day 1
// https://adventofcode.com/2026/day/1
fun main() {
    val builder = KsplangBuilder()
    val program = builder.buildAnnotated(day1Part1())
    File("aoc25/ksplang/1-1.ksplang").writeText(program.toRunnableProgram())
    File("aoc25/ksplang/1-1.ksplang.json").writeText(program.toAnnotatedTreeJson())
    println("Generated program for day 1 part 1")
    /*
    val program2 = builder.buildAnnotated(day1Part2())
    File("aoc25/ksplang/1-2.ksplang").writeText(program2.toRunnableProgram())
    File("aoc25/ksplang/1-2.ksplang.json").writeText(program2.toAnnotatedTreeJson())
    println("Generated program for day 1 part 2")
    */
}

/**
 *  Text input, numeric output
 */
fun day1Part1() = buildComplexFunction("day1") {
    stacklen()
    // input_len
    push('\n'.code)
    push(0)
    // input_len newline 0
    roll(3, -1)
    // newline 0 input_len
    countOccurrences()
    // lines
    push(0)
    // lines result
}

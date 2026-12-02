package cz.sejsel.ksplang.aoc.days.pure

import cz.sejsel.ksplang.builder.KsplangBuilder
import cz.sejsel.ksplang.dsl.core.buildComplexFunction
import cz.sejsel.ksplang.dsl.core.doWhileNonZero
import cz.sejsel.ksplang.dsl.core.ifZero
import cz.sejsel.ksplang.std.*
import cz.sejsel.ksplang.std.add
import cz.sejsel.ksplang.std.push
import cz.sejsel.ksplang.std.swap2
import java.io.File

// Day 2
// https://adventofcode.com/2026/day/2
fun main() {
    val builder = KsplangBuilder()
    val program = builder.buildAnnotated(day2Part1())
    File("aoc26/ksplang/2-1.ksplang").writeText(program.toRunnableProgram())
    File("aoc26/ksplang/2-1.ksplang.json").writeText(program.toAnnotatedTreeJson())
    println("Generated program for day 2 part 1")
    val program2 = builder.buildAnnotated(day2Part2())
    File("aoc26/ksplang/2-2.ksplang").writeText(program2.toRunnableProgram())
    File("aoc26/ksplang/2-2.ksplang.json").writeText(program2.toAnnotatedTreeJson())
    println("Generated program for day 2 part 2")
}

/**
 *  Text input, numeric output
 */
fun day2Part1() = buildComplexFunction("day2") {
    pop() // remove newline

    // [input]
    stacklen()
    // [input] stacklen

    // remap letters to characters
    for ((letter, num) in listOf('r' to 0, 'o' to 1, 'y' to 2, 'g' to 3, 'b' to 4, 'v' to 5)) {
        // [input] stacklen
        dup()
        push(0)
        swap2()
        // [input] stacklen 0 stacklen
        push(letter.code)
        push(num)
        // [input] stacklen 0 stacklen letter number
        replaceInSlice()
        // [input] stacklen
    }

    // add a leading 0 (initial position)
    pushManyBottom(0, 1)

    push(0)
    push(0)
    // [input] stacklen 0 0
    // [input] stacklen result pos

    doWhileNonZero {
        // [input] stacklen result pos
        dup()
        yoink()
        // [input] stacklen result pos input[pos]
        dupSecond()
        inc()
        yoink()
        // [input] stacklen result pos input[pos] input[pos+1]
        swap2()
        sub()
        // [input] stacklen result pos input[pos-1]-input[pos]
        push(6)
        swap2()
        modulo()
        // [input] stacklen result pos input[pos-1]-input[pos]%6
        ifZero {
            add(6)
        }
        // [input] stacklen result pos distance
        roll(3, -1)
        // [input] stacklen pos distance result
        add()
        // [input] stacklen pos distance+result
        swap2()
        // [input] stacklen distance+result pos
        inc()
        // [input] stacklen distance+result pos+1
        dupThird()
        dupSecond()
        // [input] stacklen distance+result pos+1 stacklen pos+1
        subabs()
        // [input] stacklen distance+result pos+1 |pos+1-stacklen|
    }
    // [input] stacklen distance+result 0
    pop()
    leaveTop()
}

/**
 *  Text input, numeric output
 */
fun day2Part2() = buildComplexFunction("day2Part2") {
    pop() // remove newline

    // [input]
    stacklen()
    // [input] stacklen

    // remap letters to characters
    for ((index, letter) in listOf('r', 'o', 'y', 'g', 'b', 'v').withIndex()) {
        // [input] stacklen [count]
        push(letter.code)
        push(0)
        // [input] stacklen [count] letter 0
        dupKthZeroIndexed(index + 2)
        // [input] stacklen [count] letter 0 stacklen
        countOccurrences()
        // [input] stacklen [counts.. letter_count]
    }

    // pattern is always repeat self until exhausted, then go to value 5 away,
    // which reduces to (sum of count(letter)*6 - 1) + 1, the +1 coming from us already standing on top of the first value
    // which can be simplified as sum(counts)*6-5
    repeat(5) {
        add()
    }
    mul(6)
    push(-5)
    add()
    leaveTop()
}

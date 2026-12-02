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

// Day 1
// https://adventofcode.com/2026/day/1
fun main() {
    val builder = KsplangBuilder()
    val program = builder.buildAnnotated(day1(invertSort = false))
    File("aoc26/ksplang/1-1.ksplang").writeText(program.toRunnableProgram())
    File("aoc26/ksplang/1-1.ksplang.json").writeText(program.toAnnotatedTreeJson())
    println("Generated program for day 1 part 1")
    val program2 = builder.buildAnnotated(day1(invertSort = true))
    File("aoc26/ksplang/1-2.ksplang").writeText(program2.toRunnableProgram())
    File("aoc26/ksplang/1-2.ksplang.json").writeText(program2.toAnnotatedTreeJson())
    println("Generated program for day 1 part 2")
}

/**
 *  Numeric input, numeric output
 */
fun day1(invertSort: Boolean) = buildComplexFunction("day1") {
    // [input]
    stacklen()
    // [input] input_len
    dup()
    // [input] input_len input_len
    push(0)
    swap2()
    // [input] input_len 0 input_len
    findSliceMax()
    inc()
    // [input] input_len max+1
    // [input] input_len max   -- let's call that max from now on
    pushManyAndKeepLen(0)
    // [input] input_len [max*0] max
    dup(); inc(); inc()
    // [input] input_len [max*0] max max+2
    push(-1)
    swap2()
    lroll()
    // [input] [max*0] max input_len
    dup();
    // [input] [max*0] max input_len input_len-1
    // [input] [histogram] max input_len i+1
    doWhileNonZero {
        // [input] [histogram] max input_len i+1
        dec()
        // [input] [histogram] max input_len i
        dup()
        yoink()
        // [input] [histogram] max input_len i input[i]
        dupThird()
        // [input] [histogram] max input_len i input[i] input_len
        add()
        // [input] [histogram] max input_len i input_len+input[i]
        // [input] [histogram] max input_len i index
        dup()
        yoinkDestructive()
        // [input] [histogram] max input_len i index s[index]
        inc()
        // [input] [histogram] max input_len i index s[index]+1
        swap2()
        yeet()
        // [input] [histogram] max input_len i   -- histogram[input[i]] was incremented
        CS()
    }
    // [input] [histogram] max input_len 0  -- and histogram is populated
    pop()

    // histogram fits reasonably within 32-bit, so we can encode the positions in the same value as [histogram][index],
    // which will sort well; let's assume it's 31-bit so we can just add to |

    // [input] [histogram] max input_len
    dupSecond()
    // [input] [histogram] max input_len max
    // [input] [histogram] max input_len i+1
    doWhileNonZero {
        // [input] [histogram] max input_len i+1
        dec()
        // [input] [histogram] max input_len i
        dupAb()
        // [input] [histogram] max input_len i input_len i
        add()
        // [input] [histogram] max input_len i input_len+i
        dup()
        yoinkDestructive()
        // [input] [histogram] max input_len i input_len+i histogram[i]
        if (invertSort) {
            ifZero(popChecked = false) { } otherwise {
                push(2147483648)
                swap2()
                sub()
            }
        }
        push(32)
        bitshift()
        // [input] [histogram] max input_len i input_len+i histogram[i]<<32
        dupThird()
        add()
        // [input] [histogram] max input_len i input_len+i (histogram[i]<<32)|i
        swap2()
        yeet()
        // [input] [histogram] max input_len i;   -- histogram[i] = (histogram[i]<<32)|i
        CS()
    }
    // [input] [histogram] max input_len 0;  -- histogram is all transformed
    pop()

    // now it's a little annoying since we only have sorting implemented on the bottom of the stack
    // rather than for an arbitrary slice, so we drop the input

    // [input] [histogram] max input_len
    dupAb()
    add(); inc(); inc()
    // [input] [histogram] max input_len max+input_len+2
    dupSecond()

    // [input] [histogram] max input_len max+input_len+2 input_len
    popManyBottomWithStacklen()
    // [histogram] max input_len
    pop()
    sort()
    // [values] top6 top5 top4 top3 top2 top1
    decode()
    // [values] top3 top2 top1_decoded
    swap2()
    // [values] top3 top1_decode top2
    decode()
    // [values] top3 top1_decode top2_decoded
    roll(3, -1)
    // [values] top1_decode top2_decoded top3
    decode()
    mul()
    mul()
    // [values] top6 top5 top4 top1_decode*top2_decoded*top3_decoded
    leaveTop()
    // top1_decode*top2_decoded*top3_decoded
}

fun Block.decode() = function {
    push(4294967296)
    swap2()
    modulo()
}

// TODO: Port to stdlib
/**
 * Signature: `[stack] stacklen n -> [stack but bottom n values are gone]`
 */
fun ComplexBlock.popManyBottomWithStacklen() = complexFunction("popManyBottom") {
    ifZero(popChecked = false) {
        pop()
    } otherwise {
        // [stack] stacklen n
        // we must set as stack[n-1] = n so we can pop it from the top
        dup(); dup()
        // [stack] stacklen n n n
        dec()
        // [stack] stacklen n n n-1
        yeet()
        // [stack] stacklen n;   -- stack[n-1] = n
        negate()
        // [stack] stacklen -n
        swap2()
        lroll()
        // stack[n:] stack[0:n-1]
        dec(); // we already effectively removed one value by replacing it with the n
        popMany()
        // stack[n:]
    }
}

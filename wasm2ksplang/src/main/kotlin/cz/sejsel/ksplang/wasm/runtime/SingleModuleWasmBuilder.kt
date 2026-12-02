package cz.sejsel.ksplang.wasm.runtime

import cz.sejsel.ksplang.dsl.core.ComplexBlock
import cz.sejsel.ksplang.dsl.core.ComplexFunction
import cz.sejsel.ksplang.dsl.core.KsplangProgram
import cz.sejsel.ksplang.dsl.core.KsplangProgramBuilder
import cz.sejsel.ksplang.dsl.core.ProgramFunctionBase
import cz.sejsel.ksplang.dsl.core.doWhileNonZero
import cz.sejsel.ksplang.dsl.core.ifZero
import cz.sejsel.ksplang.dsl.core.otherwise
import cz.sejsel.ksplang.std.add
import cz.sejsel.ksplang.std.dec
import cz.sejsel.ksplang.std.dup
import cz.sejsel.ksplang.std.dupAb
import cz.sejsel.ksplang.std.dupThird
import cz.sejsel.ksplang.std.mul
import cz.sejsel.ksplang.std.negate
import cz.sejsel.ksplang.std.popMany
import cz.sejsel.ksplang.std.push
import cz.sejsel.ksplang.std.pushOn
import cz.sejsel.ksplang.std.roll
import cz.sejsel.ksplang.std.sgn
import cz.sejsel.ksplang.std.stacklenWithMin
import cz.sejsel.ksplang.std.sub
import cz.sejsel.ksplang.std.swap2
import cz.sejsel.ksplang.std.yeet
import cz.sejsel.ksplang.std.yoink
import cz.sejsel.ksplang.wasm.InstantiatedKsplangWasmModule

class SingleModuleWasmBuilder(
    private val module: InstantiatedKsplangWasmModule,
    private val builder: KsplangProgramBuilder,
    private val body: ComplexBlock,
    val indices: SingleMemoryRuntimeIndexes,
) : WasmBuilder {
    private var bodyCalled = false

    override fun getExportedFunction(name: String): ProgramFunctionBase? = module.getExportedFunction(builder, name)

    override fun body(block: ComplexBlock.() -> Unit) {
        check(!bodyCalled) { "Body can only be set once" }
        bodyCalled = true

        block(body)
    }

    override fun ComplexBlock.getInputSize() = complexFunction("inputSize") {
        push(indices.inputLenIndex)
        yoink()
    }

    override fun ComplexBlock.getFunctionAddress(): ComplexFunction = complexFunction("getFunctionAddress") {
        // i
        push(indices.funTableStartIndex)
        add()
        yoink()
    }

    private fun ComplexBlock.toInputIndex() {
        // input starts at memStartIndex + memSize * 65536
        // i
        push(indices.memSizeIndex)
        yoink()
        // i mem_size
        push(65536)
        mul()
        // i mem_size*65536

        push(indices.memDataStartIndex)
        // i mem_size*65536 mem_start
        add()
        // i mem_start+mem_size*65536
        add()
        // i+mem_start+mem_size*65536
    }

    /**
     * Signature: ```i -> input[i]```
     */
    override fun ComplexBlock.yoinkInput() = complexFunction("yoinkInput") {
        // i
        toInputIndex()
        // i+mem_start+mem_size*65536
        yoink()
    }

    override fun ComplexBlock.yeetInput(): ComplexFunction = complexFunction("yeetInput") {
        // value index
        toInputIndex()
        // value real_index
        yeet()
    }

    /**
     * Signature: ``` -> input[k]```
     */
    override fun ComplexBlock.yoinkInput(index: Int) = complexFunction("yoinkInput($index)") {
        // input starts at memDataStartIndex + memSize * 65536

        push(indices.memSizeIndex)
        yoink()
        // mem_size
        push(65536)
        mul()
        // mem_size*65536

        push(indices.memDataStartIndex + index)
        // mem_size*65536 mem_start+k
        add()
        // k+mem_start+mem_size*65536
        yoink()
    }

    /**
     * Signature: ```-> globals[index]```
     */
    override fun ComplexBlock.yoinkGlobal(index: Int): ComplexFunction = complexFunction("getGlobal($index)") {
        push(indices.globalsStartIndex + index)
        yoink()
    }

    /**
     * Signature : ```v -> globals[index] = v```
     */
    override fun ComplexBlock.yeetGlobal(index: Int): ComplexFunction = complexFunction("yeetGlobal($index)") {
        // v
        push(indices.globalsStartIndex + index)
        // v i
        yeet()
    }

    /**
     * Signature: ```i -> memory[i]```
     */
    override fun ComplexBlock.yoinkMemory(): ComplexFunction = complexFunction("yoinkMemory") {
        // Important note: we do no bounds checking here, that goes against the WASM spec, but it would be very slow.
        // it would also require us to keep track of current data len (page count is not enough) - one extra value

        // i
        push(indices.memDataStartIndex)
        // i mem_start
        add()
        // mem_start+i
        yoink()
    }

    /**
     * Signature: ``` -> memory[index]```
     */
    override fun ComplexBlock.yoinkMemory(index: Int): ComplexFunction = complexFunction("yoinkMemory($index)") {
        push(indices.memDataStartIndex + index)
        yoink()
    }

    /** Signature: ```v i -> memory[i] = v``` */
    override fun ComplexBlock.yeetMemory(): ComplexFunction = complexFunction("yeetMemory") {
        // val i
        push(indices.memDataStartIndex)
        add()
        // val mem_start+i
        yeet()
    }

    override fun ComplexBlock.getMemorySize(): ComplexFunction = complexFunction("getMemorySize"){
        push(indices.memSizeIndex)
        yoink()
    }

    override fun ComplexBlock.growMemory(): ComplexFunction = complexFunction("growMemory") {
        // If we would hit memory max size, we must fail (return -1), otherwise return old size

        // pages
        dup()
        sgn()
        // pages sgn(pages)
        inc()
        ifZero(popChecked = true) {
            // negative page count, we fail (return -1)
            // pages
            push(-1)
            pop2()
        } otherwise {
            // pages
            ifZero {
                // 0
                pushOn(0, indices.memSizeIndex)
                yoink()
                // 0 oldSize
                pop2()
                // oldSize
            } otherwise {
                // pages
                push(indices.memSizeIndex)
                yoink()
                // pages oldSize
                push(indices.memMaxSizeIndex)
                yoink()
                // pages oldSize maxSize
                dupThird(); dupThird()
                // pages oldSize maxSize pages oldSize
                add()
                // pages oldSize maxSize newSize
                sub()
                // pages oldSize maxSize-newSize
                sgn()
                // pages oldSize sgn(maxSize-newSize)
                //               ^ positive if there is leftover space
                //                 0 if we hit the limit perfectly
                //                 negative if we exceed the limit
                inc()
                ifZero(popChecked = true) {
                    // does not fit, return -1
                    // pages oldSize
                    push(-1)
                    pop2()
                    pop2()
                    // -1
                } otherwise {
                    // pages oldSize
                    dupAb(); add()
                    // pages oldSize newSize
                    push(indices.memSizeIndex)
                    yeet()
                    // pages oldSize ; mem_size updated
                    swap2()
                    dup()
                    // oldSize pages pages
                    doWhileNonZero {
                        // oldSize pages remainingPages
                        pushManyZeroes(65536)
                        // oldSize pages remainingPages [65536 * 0]
                        roll(65536 + 3, -3)
                        // [65536 * 0] oldSize pages remainingPages
                        dec()
                        // [65536 * 0] oldSize pages remainingPages-1
                        CS()
                    }
                    // [65536*pages * 0] oldSize pages 0
                    pop()
                    // now we need to move into the correct position, for that we unfortunately need stacklen;
                    // thankfully we can skip most of it because we have a good lower bound:
                    //   mem_data_start + newSize*65536 + input_len
                    // [65536*pages * 0] oldSize pages
                    dupAb()
                    add()
                    // [65536*pages * 0] oldSize pages oldSize+pages
                    // [65536*pages * 0] oldSize pages newSize
                    mul(65536) // cannot overflow due to 32bit mem address limit
                    // [65536*pages * 0] oldSize pages newSize*65536
                    push(indices.inputLenIndex)
                    yoink()
                    // [65536*pages * 0] oldSize pages newSize*65536 inputLen
                    push(indices.memDataStartIndex)
                    // [65536*pages * 0] oldSize pages newSize*65536 inputLen memStart
                    add()
                    add()
                    // [65536*pages * 0] oldSize pages newSize*65536+inputLen+memStart
                    stacklenWithMin()
                    // [65536*pages * 0] oldSize pages stacklen
                    dupThird()
                    // [65536*pages * 0] oldSize pages stacklen oldSize
                    dupThird()
                    // [65536*pages * 0] oldSize pages stacklen oldSize pages
                    mul(65536)
                    // [65536*pages * 0] oldSize pages stacklen oldSize pages*65536
                    add(4)
                    // [65536*pages * 0] oldSize pages stacklen oldSize pages*65536+4
                    push(1)
                    swap2()
                    // [65536*pages * 0] oldSize pages stacklen oldSize 1 pages*65536+4
                    lroll() // increasing stacklen
                    // oldSize [65536*pages * 0] oldSize pages stacklen-1
                    roll(3, 2)
                    // oldSize [65536*pages * 0] pages stacklen-1 oldSize
                    mul(65536)
                    // oldSize [65536*pages * 0] pages stacklen-1 oldSize*65536
                    push(indices.memDataStartIndex)
                    add()
                    // oldSize [65536*pages * 0] pages stacklen-1 oldSize*65536+memStart
                    sub() // reducing stacklen
                    // oldSize [65536*pages * 0] pages stacklen-oldSize*65536+memStart
                    swap2()
                    // oldSize [65536*pages * 0] stacklen-oldSize*65536+memStart pages
                    mul(65536)
                    swap2()
                    // oldSize [65536*pages * 0] pages*65536 stacklen-oldSize*65536+memStart
                    lroll() // newly allocated memory moved to its place
                    // oldSize
                }
            }
        }
    }

    override fun ComplexBlock.yeetOutput(): ComplexFunction {
        TODO("Not yet implemented")
    }

    override fun ComplexBlock.getOutputSize(): ComplexFunction = complexFunction("getOutputSize") {
        yoink(indices.outputLenIndex)
    }

    override fun ComplexBlock.replaceOutput(): ComplexFunction {
        TODO("Not yet implemented")
    }

    override fun ComplexBlock.yoinkOutput(): ComplexFunction {
        TODO("Not yet implemented")
    }

    override fun ComplexBlock.keepOnlyMemoryPtr(): ComplexFunction = complexFunction("keepOnlyMemoryPtr") {
        // ptr
        push(indices.inputLenIndex)
        yoink()
        // ptr inputLen
        push(indices.memDataStartIndex)
        // ptr inputLen memStart
        push(indices.memSizeIndex)
        yoink()
        mul(65536)
        // ptr inputLen memStart memSize*65536
        add()
        add()
        // ptr inputLen+memStart+memSize*65536
        stacklenWithMin()
        // [stack] ptr stacklen+1
        dec()
        swap2()
        // [stack] stacklen ptr
        push(indices.memDataStartIndex); add()
        // [stack] stacklen ptr_real
        inc()
        // [stack] stacklen ptr_real+1
        // [stack] stacklen start

        // Prepare data for access after roll. Thankfully, len is already where it needs to be (new top)
        dup()
        // [stack] stacklen start start
        add(-2)
        // [stack] stacklen start start-2
        dupThird()
        // [stack] stacklen start start-2 stacklen
        swap2()
        yeet()
        // [stack] stacklen start
        //   s[start-1] = len
        //   s[start-2] = stacklen
        // [stack] stacklen start
        negate(); swap2()
        // [stack] -start stacklen
        lroll() // roll(stacklen, -start)
        // [output] [stack] old_stacklen len
        // [output] [stack] remove_len+2+len len
        sub()
        // [output] [stack] remove_len+2
        add(-2)
        // [output] [stack] remove_len
        popMany()
    }

    override fun build(): KsplangProgram = builder.build()
}
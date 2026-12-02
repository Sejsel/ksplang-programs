package cz.sejsel.ksplang.wasm.runtime

import com.dylibso.chicory.runtime.GlobalInstance
import com.dylibso.chicory.runtime.Memory
import com.dylibso.chicory.wasm.types.ValType
import cz.sejsel.ksplang.dsl.core.ComplexBlock
import cz.sejsel.ksplang.dsl.core.ComplexFunction
import cz.sejsel.ksplang.dsl.core.KsplangProgram
import cz.sejsel.ksplang.dsl.core.ProgramFunctionBase
import cz.sejsel.ksplang.dsl.core.program
import cz.sejsel.ksplang.dsl.core.pushAddressOf
import cz.sejsel.ksplang.dsl.core.whileNonZero
import cz.sejsel.ksplang.std.add
import cz.sejsel.ksplang.std.dec
import cz.sejsel.ksplang.std.dup
import cz.sejsel.ksplang.std.dupKthZeroIndexed
import cz.sejsel.ksplang.std.negate
import cz.sejsel.ksplang.std.push
import cz.sejsel.ksplang.std.roll
import cz.sejsel.ksplang.std.stacklen
import cz.sejsel.ksplang.std.swap2
import cz.sejsel.ksplang.wasm.InstantiatedKsplangWasmModule
import getGlobals
import getTables
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.forEach

private val logger = KotlinLogging.logger {}

interface WasmBuilder {
    fun getExportedFunction(name: String): ProgramFunctionBase?

    fun body(block: ComplexBlock.() -> Unit)

    fun ComplexBlock.getInputSize(): ComplexFunction
    fun ComplexBlock.getFunctionAddress(): ComplexFunction
    fun ComplexBlock.yoinkInput(): ComplexFunction
    /** Signature: ```index value -> input[index] = value``` */
    fun ComplexBlock.yeetInput(): ComplexFunction
    fun ComplexBlock.yoinkInput(index: Int): ComplexFunction
    fun ComplexBlock.yoinkGlobal(index: Int): ComplexFunction
    fun ComplexBlock.yeetGlobal(index: Int): ComplexFunction
    fun ComplexBlock.yoinkMemory(): ComplexFunction
    fun ComplexBlock.yoinkMemory(index: Int): ComplexFunction
    /** Signature: ```v i -> memory[i] = v``` */
    fun ComplexBlock.yeetMemory(): ComplexFunction
    fun ComplexBlock.getMemorySize(): ComplexFunction
    fun ComplexBlock.growMemory(): ComplexFunction
    /** Signature: ```val -> output[len++] = val``` */
    fun ComplexBlock.yeetOutput(): ComplexFunction
    /** Signature: ``` -> output_len``` */
    fun ComplexBlock.getOutputSize(): ComplexFunction
    /** Signature: ```v i -> output[i] = val``` */
    fun ComplexBlock.replaceOutput(): ComplexFunction
    /** Signature: ```i -> output[i]``` */
    fun ComplexBlock.yoinkOutput(): ComplexFunction
    /**
     * Given a memory pointer to a slice (len as first element, then len elements), remove everything
     * else on the ksplang stack. **Destroys the runtime layout**, useful at the end of programs.
     *
     * Signature: ```ptr -> mem[ptr+1] ... mem[ptr+1+mem[ptr]]```
     */
    fun ComplexBlock.keepOnlyMemoryPtr(): ComplexFunction

    fun build(): KsplangProgram
}

/**
 * Build a ksplang program with one embedded WASM module, and run one of its functions as the main body.
 */
fun buildSingleModuleProgram(
    module: InstantiatedKsplangWasmModule,
    ignoreUnusedMemory: Boolean = true,
    block: ((WasmBuilder).() -> Unit),
): KsplangProgram {
    return program {
        // Add functions from WASM module to the program
        module.install(this)

        body {
            // TODO: Ensure we ran start before this!

            val runtimeData = module.toRuntimeData(ignoreUnusedMemory)
            val builder: WasmBuilder = if (runtimeData.memory.isEmpty()) {
                val indices = initializeNoMemoryWasmRuntimeData(runtimeData)

                // The stack now starts with
                // 0 input_len [globals] [fun_table] [input]

                NoMemoryWasmBuilder(
                    builder = this@program,
                    body = this,
                    indices = indices,
                    module = module
                )
            } else if (runtimeData.memory.size == 1) {
                val indices = initializeSingleMemoryWasmRuntimeData(runtimeData)

                // The stack now starts with
                // 0 input_len [globals] [fun_table] [mem_size mem_max_size [mem_pages]] [input]

                SingleModuleWasmBuilder(
                    builder = this@program,
                    body = this,
                    indices = indices,
                    module = module
                )
            } else {
                error("Multiple memories not supported")
            }

            module.getGetGlobalFunctions().forEach { (index, function) ->
                function.setBody {
                    // TODO: For immutable globals, we can just push, they would not even have to be in runtime data
                    with(builder) { yoinkGlobal(index) }
                }
            }

            module.getSetGlobalFunctions().forEach { (index, function) ->
                function.setBody {
                    with(builder) { yeetGlobal(index) }
                }
            }

            module.getGetMemoryFunction()?.let {
                it.setBody {
                    with(builder) { yoinkMemory() }
                }
            }

            module.getSetMemoryFunction()?.let {
                it.setBody {
                    with(builder) { yeetMemory() }
                }
            }

            module.getGetMemorySizeFunction()?.let {
                it.setBody {
                    with(builder) { getMemorySize() }
                }
            }

            module.getGrowMemoryFunction()?.let {
                it.setBody {
                    with(builder) { growMemory() }
                }
            }

            module.getReadInputFunction()?.let {
                it.setBody {
                    with(builder) { yoinkInput() }
                }
            }

            module.getGetInputSizeFunction()?.let {
                it.setBody {
                    with(builder) { getInputSize() }
                }
            }

            module.getGetFunctionAddressFunction()?.let {
                it.setBody {
                    with(builder) { getFunctionAddress() }
                }
            }

            module.getSaveRawFunction()?.let {
                it.setBody {
                    with(builder) { yeetMemory() }
                }
            }

            module.getReadRawFunction()?.let {
                it.setBody {
                    with(builder) { yoinkMemory() }
                }
            }

            module.getSetInputFunction()?.let {
                it.setBody {
                    with(builder) { yeetInput() }
                }
            }

            module.getPushOutputFunction()?.let {
                it.setBody {
                    with(builder) { yeetOutput() }
                }
            }

            module.getReadOutputFunction()?.let {
                it.setBody {
                    with(builder) { yoinkOutput() }
                }
            }

            module.getGetOutputSizeFunction()?.let {
                it.setBody {
                    with(builder) { getOutputSize() }
                }
            }

            module.getReplaceOutputFunction()?.let {
                it.setBody {
                    with(builder) { replaceOutput() }
                }
            }


            builder.block()
        }
    }
}

fun InstantiatedKsplangWasmModule.toRuntimeData(ignoreUnusedMemory: Boolean): RuntimeData {
    // Chicory Store only has exported values from each Instance,
    // to get everything, we have to go through Instances
    val globals = instance.getGlobals().map {
        // TODO: When adding F32/F64, just check it works as expected, it is most likely fine
        check(it.type in listOf(ValType.I32, ValType.I64)) { "Unsupported type" }
        check(it.valueHigh == 0L) { "Unsupported high part" }
        it
    }
    val memories = instance.memory()?.let {
        // Only include the memory if it's actually used
        if (isMemoryUsed) {
            logger.debug { "WASM memory found and it is used. "}
            listOf(instance.memory())
        } else if (ignoreUnusedMemory) {
            logger.debug { "WASM memory is unused, ignoring it. "}
            emptyList<Memory>()
        } else {
            logger.debug { "WASM memory is unused, configured NOT to ignore it. "}
            listOf(instance.memory())
        }
    } ?: emptyList<Memory>()
    val tables = instance.getTables()
    val funTable: List<ProgramFunctionBase?> = if (tables.isEmpty()) {
        emptyList()
    } else {
        check(tables.size == 1) { "Multiple tables not supported" }
        val table = tables[0]
        check(table.elementType() == ValType.FuncRef) { "Only funcref tables supported" }
        (0..<table.size()).map { i ->
            val refId = table.ref(i)
            if (refId == -1) null else {
                getFunction(i)
            }
        }
    }
    return RuntimeData(globals, funTable, memories)
}

data class RuntimeData(
    val globals: List<GlobalInstance>,
    val funTable: List<ProgramFunctionBase?>,
    val memory: List<Memory>,
)

data class SingleMemoryRuntimeIndexes(
    val inputLenIndex: Int,
    val outputLenIndex: Int,
    val globalsStartIndex: Int,
    val globalsCount: Int,
    val funTableStartIndex: Int,
    val funTableCount: Int,
    val memSizeIndex: Int,
    val memMaxSizeIndex: Int,
    val memDataStartIndex: Int,
)

data class NoMemoryRuntimeIndexes(
    val inputLenIndex: Int,
    val outputLenIndex: Int,
    val globalsStartIndex: Int,
    val globalsCount: Int,
    val funTableStartIndex: Int,
    val funTableCount: Int,
    val inputStartIndex: Int,
)


// input -> 0 input_len output_len [globals] [fun_table] [input] [output]
//          ^ leaving that available for L-swap or other optimizations
// input is statically adressable
private fun ComplexBlock.initializeNoMemoryWasmRuntimeData(runtimeData: RuntimeData): NoMemoryRuntimeIndexes {
    check(runtimeData.memory.isEmpty())

    // [input]
    stacklen()
    // [input] inputlen
    push(0)
    push(0)
    // [input] inputlen 0 0
    roll(3, 1)
    // [input] 0 inputlen 0
    runtimeData.globals.forEach {
        push(it.value)
    }
    // [input] 0 inputlen 0 [globals]
    runtimeData.funTable.forEach {
        if (it != null) pushAddressOf(it) else push(-1)
    }
    // [input] 0 inputlen 0 [globals] [fun_table]

    val staticSize = 3 + runtimeData.globals.size + runtimeData.funTable.size
    dupKthZeroIndexed(staticSize - 2)

    // [input] 0 inputlen 0 [globals] [fun_table] inputlen
    dup()
    push(staticSize)
    add()
    // [input] 0 inputlen 0 [globals] [fun_table] inputlen inputlen+static_size
    swap2()
    negate()
    swap2()
    // [input] 0 inputlen 0 [globals] [fun_table] -inputlen inputlen+static_size
    lroll()
    // 0 inputlen 0 [globals] [fun_table] [input]
    return NoMemoryRuntimeIndexes(
        inputLenIndex = 1,
        outputLenIndex = 2,
        globalsStartIndex = 3,
        globalsCount = runtimeData.globals.size,
        funTableStartIndex = 3 + runtimeData.globals.size,
        funTableCount = runtimeData.funTable.size,
        inputStartIndex = 3 + runtimeData.globals.size + runtimeData.funTable.size,
    )
}

// input -> 0 input_len [globals] [fun_table] [mem_size mem_max_size [mem_pages]] [input]
//          ^ leaving that available for L-swap or other optimizations
// everything up to mem_pages is static size, so we can have access to memory without indirect addressing
// input moves with memory growth, it starts at static_size + mem_size * 65536
// all instantiations must be finished at this point
private fun ComplexBlock.initializeSingleMemoryWasmRuntimeData(runtimeData: RuntimeData): SingleMemoryRuntimeIndexes {
    check(runtimeData.memory.size == 1)
    val memory = runtimeData.memory.single()

    // [input]
    stacklen()
    push(0)
    push(0)
    // [input] inputlen 0 0
    roll(3, 1)
    // [input] 0 inputlen 0
    runtimeData.globals.forEach {
        push(it.value)
    }
    // [input] 0 inputlen 0 [globals]
    runtimeData.funTable.forEach {
        if (it != null) {
            pushAddressOf(it)
        } else {
            push(-1)
        }
    }
    // [input] 0 inputlen 0 [globals] [fun_table]
    push(memory.pages())
    // [input] 0 inputlen 0 [globals] [fun_table] mem_size
    push(memory.maximumPages())
    // [input] 0 inputlen [globals] [fun_table] mem_size mem_max_size

    val chunks = MemoryChunker.chunkMemory(memory, minZeroesToChunk = 200)
    chunks.forEach {
        when (it) {
            is MemoryChunk.Element -> {
                push(it.long.toUByte().toLong())
            }

            is MemoryChunk.Zeroes -> pushManyZeroes(it.count.toLong())
        }
    }

    val staticSize = 3 + runtimeData.globals.size + runtimeData.funTable.size + 2
    val memorySize = memory.pages() * 65536L
    dupKthZeroIndexed(staticSize + memorySize - 2)
    // [input] 0 inputlen 0 [globals] [fun_table] mem_size mem_max_size [mem] inputlen
    dup()
    push(staticSize + memorySize)
    add()
    // [input] 0 inputlen 0 [globals] [fun_table] mem_size mem_max_size [mem] inputlen inputlen+static_size+mem_size
    swap2()
    negate()
    swap2()
    // [input] 0 inputlen 0 [globals] [fun_table] mem_size mem_max_size [mem] -inputlen inputlen+static_size+mem_size
    lroll()
    // 0 inputlen 0 [globals] [fun_table] mem_size mem_max_size [mem] [input]

    return SingleMemoryRuntimeIndexes(
        inputLenIndex = 1,
        outputLenIndex = 2,
        globalsStartIndex = 3,
        globalsCount = runtimeData.globals.size,
        funTableStartIndex = 3 + runtimeData.globals.size,
        funTableCount = runtimeData.funTable.size,
        memSizeIndex = 3 + runtimeData.globals.size + runtimeData.funTable.size,
        memMaxSizeIndex = 4 + runtimeData.globals.size + runtimeData.funTable.size,
        memDataStartIndex = 5 + runtimeData.globals.size + runtimeData.funTable.size,
    )
}

private const val ZEROES_PER_ITERATION = 100

/**
 * Allocates a block of zeroes into the stack, starting from position `from` and with length `len`.
 *
 * Signature:  -> [0 0 0 0... 0 0 0 0]
 */
fun ComplexBlock.pushManyZeroes(count: Long) = complexFunction("pushManyZeroes($count)") {
    require(count >= 0L) { "Count must be non-negative, got $count" }
    if (count == 0L) {
        return@complexFunction
    }

    if (count < ZEROES_PER_ITERATION) {
        push(0)
        repeat((count - 1).toInt()) {
            CS()
        }
        // [count * 0]
    } else {
        val iterations = count / ZEROES_PER_ITERATION
        val remainder = count % ZEROES_PER_ITERATION
        push(iterations)
        // i
        whileNonZero {
            // [000] i
            push(0)
            repeat(ZEROES_PER_ITERATION - 1) {
                CS()
            }
            // [000] i [ZEROES_PER_ITERATION * 0]
            roll((ZEROES_PER_ITERATION + 1).toLong(), -1)
            // [000] i
            dec()
            // [000] i-1
        }
        // [000]
        repeat(remainder.toInt()) {
            CS()
        }
    }
    // [count * 0]
}

object MemoryChunker {
    fun chunkMemory(memory: Memory, minZeroesToChunk: Int): List<MemoryChunk> {
        val size = (memory.pages() * 65536)

        val chunks = mutableListOf<MemoryChunk>()
        var zeroes = 0
        for (i in 0 until size) {
            val value = memory.read(i)
            if (value == 0.toByte()) {
                zeroes++
            } else {
                if (zeroes > 0) {
                    if (zeroes >= minZeroesToChunk) {
                        chunks.add(MemoryChunk.Zeroes(zeroes))
                    } else {
                        repeat(zeroes) { chunks.add(MemoryChunk.Element(0)) }
                    }
                    zeroes = 0
                }
                chunks.add(MemoryChunk.Element(value))
            }
        }
        if (zeroes > 0) {
            if (zeroes >= minZeroesToChunk) {
                chunks.add(MemoryChunk.Zeroes(zeroes))
            } else {
                repeat(zeroes) { chunks.add(MemoryChunk.Element(0)) }
            }
        }
        return chunks
    }
}

sealed interface MemoryChunk {
    data class Element(val long: Byte) : MemoryChunk
    data class Zeroes(val count: Int) : MemoryChunk
}


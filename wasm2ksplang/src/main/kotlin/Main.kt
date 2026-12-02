import com.dylibso.chicory.runtime.HostFunction
import com.dylibso.chicory.runtime.Store
import com.dylibso.chicory.wasm.types.FunctionType
import com.dylibso.chicory.wasm.types.ValType
import cz.sejsel.ksplang.builder.KsplangBuilder
import cz.sejsel.ksplang.dsl.core.ProgramFunction0To1
import cz.sejsel.ksplang.dsl.core.call
import cz.sejsel.ksplang.wasm.KsplangWasmModuleTranslator
import cz.sejsel.ksplang.wasm.instantiateModuleFromPath
import cz.sejsel.ksplang.wasm.runtime.buildSingleModuleProgram
import java.io.File
import kotlin.io.path.Path

fun main() {
    val builder = KsplangBuilder()

    /*
     * There are two fundamental approaches to using WASM in ksplang:
     * - "static" runtime with WASM runtime data on a known (at ksplang gen time) static location on the stack.
     *   - easier to implement
     *   - better performance
     *   - harder to compose, does not allow for multiple runtimes, or dynamic module loading
     *   - all programs using WASM will be forced to use the same layouts, which can be less efficient
     * - "dynamic" runtime with runtime data on the top of the stack, with its location being passed to WASM functions.
     *   - requires one more parameter for each function call, so slower
     *       - we could omit the extra parameter when it is known not to be needed, which can be decided statically
     *   - and a bit more annoying to implement
     *   - it would be possible to implement functions in WASM, and then expose them as to
     *     a non-wasm aware ksplang program, which could even be reasonably performant if memory/tables/globals
     *     are not used.
     *
     * We go with the static approach for now, hopefully extending it to dynamic would not be too hard,
     * we could maybe make some wrapper over the static version.
     */

    // WASM has *memories* with page size of 65536 bytes.
    // Our values are 8 bytes, but we won't be packing the values for now, as it would
    // slow down memory access significantly. Memory is comparatively cheap, we can
    // afford using 8 times more than necessary.

    // Note that we instantiate modules statically, at ksplang generation time.
    // This allows us to statically know what module a function belongs to when generating its code,
    // completely removing the need for a runtime module representation.
    // Additionally, the runtime store can be simplified drastically, the only dynamically accessed
    // part is the function list (through call_indirect), and it does not change during execution.

    // TODO: This is all very manual for now, you need to use the correct incantations
    //  in the correct order or things blow up (silently).

    /*
    val wasmStore = Store()
    val translator = KsplangWasmModuleTranslator()
    val addWasmModule = instantiateModuleFromPath(translator, Path("wasm/add.wasm"), name = "add", store)


    val ksplang = program {
        // Add functions from WASM module to the program
        addWasmModule.install(this)

        // Export functions from module for easy access
        val addFunction = addWasmModule.getExportedFunction(this, "add")!! as ProgramFunction2To1

        body {
            // TODO: Ensure we ran start before this!

            initializeSingleMemoryWasmRuntimeData(addWasmModule.toRuntimeData())
            auto {
                val stacklen = stacklen()
                val input = Slice(0.const, copy(stacklen))

                val allocator = Allocator(copy(stacklen))
                //val arena = alloc(allocator, ARENA_ELEMENTS.const)

                val a = yoink(input.from)
                val b = yoink(add(input.from, 1))
                val result = call(addFunction, a, b)
                keepOnly(result)
            }
        }
    }
     */
    val translator = KsplangWasmModuleTranslator()

    val store = Store()
    val module = instantiateModuleFromPath(translator, Path("wasm/ksplang_wasm.wasm"), "interpreter", store)
    val program = buildSingleModuleProgram(module) {
        val sum = getExportedFunction("sum_ksplang_result") as ProgramFunction0To1

        body {
            call(sum)
            // pointer
            keepOnlyMemoryPtr() // destroys runtime layout
        }
    }

    val referenceStore = Store()
    val input = "CS CS lensum CS funkcia ++;20 30".map { it.code.toLong() }
    referenceStore.addFunction(
        TestChicoryHostFunctions.readInput(input),
        TestChicoryHostFunctions.inputSize(input),
        TestChicoryHostFunctions.saveRaw()
    )
    val func = referenceStore.instantiate("mod", module.module.chicoryModule).export("sum_ksplang_result")!!
    val expectedResult = func.apply().single()
    println(expectedResult)

    println("Translated program tree")

    val annotated = builder.buildAnnotated(program)
    val ksplang = annotated.toRunnableProgram()
    File("interpreter.ksplang").writeText(ksplang)
    println("Saved program with ${ksplang.length} chars")
    val instructionCount = ksplang.trim().split("\\s+".toRegex()).count()
    println("Saved program with $instructionCount instructions")
    File("interpreter.ksplang.json").writeText(annotated.toAnnotatedTreeJson())
    println("Saved annotated json")
}

object TestChicoryHostFunctions {
    fun readInput(input: List<Long>): HostFunction {
        return HostFunction(
            "env",
            "read_input",
            FunctionType.of(listOf(ValType.I32), listOf(ValType.I64)),
        ) { _, args ->
            val index = args[0].toInt()
            val value = input[index]
            longArrayOf(value)
        }
    }

    fun inputSize(input: List<Long>): HostFunction {
        return HostFunction(
            "env",
            "input_size",
            FunctionType.of(listOf(), listOf(ValType.I32)),
        ) { _, args ->
            longArrayOf(input.size.toLong())
        }
    }

    fun saveRaw(): HostFunction {
        return HostFunction(
            "env",
            "save_raw_i64",
            FunctionType.of(listOf(ValType.I64, ValType.I32), listOf()),
        ) { _, args ->
            val value = args[0]
            val index = args[1].toInt()
            println("Saving raw: [$index] = $value")
            longArrayOf()
        }
    }
}


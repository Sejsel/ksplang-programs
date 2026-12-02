package cz.sejsel.ksplang.wasm.runtime

import cz.sejsel.ksplang.dsl.core.ComplexBlock
import cz.sejsel.ksplang.dsl.core.ComplexFunction
import cz.sejsel.ksplang.dsl.core.KsplangProgram
import cz.sejsel.ksplang.dsl.core.KsplangProgramBuilder
import cz.sejsel.ksplang.dsl.core.ProgramFunctionBase
import cz.sejsel.ksplang.std.add
import cz.sejsel.ksplang.std.push
import cz.sejsel.ksplang.std.yeet
import cz.sejsel.ksplang.std.yoink
import cz.sejsel.ksplang.wasm.InstantiatedKsplangWasmModule

class NoMemoryWasmBuilder(
    private val module: InstantiatedKsplangWasmModule,
    private val builder: KsplangProgramBuilder,
    private val body: ComplexBlock,
    val indices: NoMemoryRuntimeIndexes,
) : WasmBuilder {
    private var bodyCalled = false

    override fun getExportedFunction(name: String): ProgramFunctionBase? = module.getExportedFunction(builder, name)

    override fun body(block: ComplexBlock.() -> Unit) {
        check(!bodyCalled) { "Body can only be set once" }
        bodyCalled = true

        block(body)
    }

    override fun ComplexBlock.getInputSize() = complexFunction("inputSize") {
        yoink(indices.inputLenIndex)
    }

    override fun ComplexBlock.getFunctionAddress(): ComplexFunction = complexFunction("getFunctionAddress") {
        // i
        push(indices.funTableStartIndex)
        add()
        yoink()
    }

    /**
     * Signature: ```i -> input[i]```
     */
    override fun ComplexBlock.yoinkInput() = complexFunction("yoinkInput") {
        push(indices.inputStartIndex)
        add()
        yoink()
    }

    override fun ComplexBlock.yeetInput(): ComplexFunction = complexFunction("yeetInput") {
        // value index
        push(indices.inputStartIndex)
        add()
        yeet()
    }

    /**
     * Signature: ``` -> input[k]```
     */
    override fun ComplexBlock.yoinkInput(index: Int) = complexFunction("yoinkInput($index)") {
        yoink(indices.inputStartIndex + index)
    }

    /**
     * Signature: ```-> globals[index]```
     */
    override fun ComplexBlock.yoinkGlobal(index: Int): ComplexFunction = complexFunction("yoinkGlobal($index)") {
        yoink(indices.globalsStartIndex + index)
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

    override fun ComplexBlock.yoinkMemory(): ComplexFunction {
        error("Not supported")
    }

    override fun ComplexBlock.yoinkMemory(index: Int): ComplexFunction {
        error("Not supported")
    }

    override fun ComplexBlock.yeetMemory(): ComplexFunction {
        error("Not supported")
    }

    override fun ComplexBlock.getMemorySize(): ComplexFunction {
        error("Not supported")
    }

    override fun ComplexBlock.growMemory(): ComplexFunction {
        error("Not supported")
    }

    override fun ComplexBlock.yeetOutput(): ComplexFunction {
        TODO("Not yet implemented")
    }

    override fun ComplexBlock.getOutputSize(): ComplexFunction {
        TODO("Not yet implemented")
    }

    override fun ComplexBlock.replaceOutput(): ComplexFunction {
        TODO("Not yet implemented")
    }

    override fun ComplexBlock.yoinkOutput(): ComplexFunction {
        TODO("Not yet implemented")
    }

    override fun ComplexBlock.keepOnlyMemoryPtr(): ComplexFunction {
        error("Not supported")
    }

    override fun build(): KsplangProgram = builder.build()
}
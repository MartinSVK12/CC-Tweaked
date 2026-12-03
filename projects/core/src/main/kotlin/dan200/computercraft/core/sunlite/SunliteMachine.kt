package dan200.computercraft.core.sunlite

import dan200.computercraft.api.lua.ObjectArguments
import dan200.computercraft.core.apis.FSAPI
import dan200.computercraft.core.apis.handles.ReadHandle
import dan200.computercraft.core.apis.handles.WriteHandle
import dan200.computercraft.core.computer.TimeoutState
import dan200.computercraft.core.lua.ILuaMachine
import dan200.computercraft.core.lua.MachineEnvironment
import dan200.computercraft.core.lua.MachineResult
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import sunsetsatellite.sunlite.lang.Sunlite
import sunsetsatellite.sunlite.lang.Type
import sunsetsatellite.sunlite.vm.AnySLValue
import sunsetsatellite.sunlite.vm.SLArray
import sunsetsatellite.sunlite.vm.SLArrayObj
import sunsetsatellite.sunlite.vm.SLForeignObject
import sunsetsatellite.sunlite.vm.SLNil
import sunsetsatellite.sunlite.vm.SLString
import sunsetsatellite.sunlite.vm.SLValue
import sunsetsatellite.sunlite.vm.VM
import java.io.InputStream
import java.io.OutputStream
import java.util.function.Function
import kotlin.io.path.Path

class SunliteMachine : ILuaMachine {

    var timeout: TimeoutState
    var env: MachineEnvironment? = null
    var sunlite: Sunlite? = null
    var eventFilter: String? = null

    constructor(environment: MachineEnvironment, bios: InputStream) {
        env = environment
        timeout = environment.timeout
        val fs = findApi<FSAPI>()!!
        val sl = findApi<SunliteAPI>()!!
        this.sunlite = createVM(compileBios(fs, sl, bios), fs, sl, bios)
    }

    private fun compileBios(fs: FSAPI, sl: SunliteAPI, bios: InputStream): Sunlite {
        val sunlite = Sunlite(arrayOf()).apply { setVMFunctions(this, fs, sl) }
        sunlite.natives = SunliteNatives
        sunlite.reset()
        sunlite.compileOnly = true
        sunlite.compileDeps = true
        //sunlite.logToStdout = true
        //sunlite.debug = true
        //Sunlite.showDisassembly = true
        //Sunlite.showOtherDisassembly = true
        sunlite.path.add("/rom")
        sunlite.runString(bios.use { s -> s.bufferedReader().readText()}, "bios.sl")
        return sunlite
    }

    private fun createVM(compile: Sunlite, fs: FSAPI, sl: SunliteAPI, bios: InputStream): Sunlite {
        val sunlite = Sunlite(compile)
        sunlite.dontRun = true
        sunlite.logToStdout = true
        sunlite.debug = true
        sunlite.startDebugger = true
        sunlite.breakpointStrategy = 1
        //sunlite.bytecodeDebug = true
        //sunlite.stacktrace = true
        sunlite.path.add("/out/rom")
        sunlite.path.add("/out/sunlite")
        sunlite.runFile("/out/bios.slc")
        sunlite.vm.globals["<machine>"] = SLForeignObject(this)
        return sunlite
    }

    private fun setVMFunctions(sunlite: Sunlite, fs: FSAPI, sl: SunliteAPI) {
        sunlite.readStreamFunction = Function { path ->
            val arr = fs.open(path, "r")
            if(arr[0] == null){
                LOG.error("Failed to open file {} for reading! Reason: {}", path, arr[1])
                return@Function null
            }
            val h = arr[0] as ReadHandle
            val bytes = h.readAll()
            h.close()
            if(bytes == null){
                LOG.error("Failed to read file {}!", path)
                return@Function null
            }
            return@Function (bytes[0] as ByteArray).inputStream()
        }
        sunlite.writeStreamFunction = Function { path ->
            val arr = fs.open(path, "wb")
            if(arr[0] == null){
                LOG.error("Failed to open file for writing {}!", path)
                return@Function null
            }
            val h = arr[0] as WriteHandle
            return@Function object : OutputStream() {
                override fun write(b: Int) {
                    h.write(ObjectArguments(b))
                }

                override fun flush() {
                    h.flush()
                }

                override fun close() {
                    h.close()
                }
            }
        }
        sunlite.dirListFunction = Function { path ->
            return@Function fs.list(path.toString()).map { Path(it) }
        }
        sunlite.pathExistsFunction = Function { path ->
            return@Function fs.exists(path.toString())
        }
        sunlite.isDirFunction = Function { path ->
            return@Function fs.isDir(path.toString())
        }
    }

    inline fun <reified T> findApi(): T? {
        for (api in env!!.apis) {
            if(api is T){
                return api
            }
        }
        return null
    }

    override fun handleEvent(eventName: String?, arguments: Array<out Any?>?): MachineResult? {
        //LOG.info("Event: $eventName")
        //LOG.info("Event arguments: ${arguments.contentToString()}")
        if (eventFilter != null && eventName != null && (eventName != eventFilter) && (eventName != "terminate")) {
            return MachineResult.OK
        }

        val vm = sunlite?.vm

        if(vm?.state == VM.ThreadState.BREAKPOINT){
            try {
                vm.run()
                if(vm.state == VM.ThreadState.SUSPENDED){
                    eventFilter = if(vm.yieldValue is SLNil) null else vm.yieldValue?.value?.toString()
                }
            } catch (e: Exception) {
                close()
                LOG.error("Error running Sunlite VM", e)
                vm.printStacktrace(e.message.toString())
                return MachineResult.error(e)
            }
            return MachineResult.OK
        }

        if(eventName == null && vm?.state == VM.ThreadState.INITIALIZED){
            try {
                vm.run()
                if(vm.state == VM.ThreadState.SUSPENDED){
                    eventFilter = if(vm.yieldValue is SLNil) null else vm.yieldValue?.value?.toString()
                }
            } catch (e: Exception) {
                close()
                LOG.error("Error running Sunlite VM", e)
                vm.printStacktrace(e.message.toString())
                return MachineResult.error(e)
            }
        } else if(eventName != null && vm?.state == VM.ThreadState.SUSPENDED){
            try {
                val values: MutableList<AnySLValue> = arguments?.map { SLValue.of(it, vm) }?.toMutableList() ?: mutableListOf()
                values.addFirst(SLString(eventName))
                val arr = SLArray((arguments?.size?.plus(1)) ?: 1, vm, Type.NULLABLE_ANY)
                arr.overwrite(values.toTypedArray())
                eventFilter = null
                vm.resume(if(arguments == null) SLString(eventName) else SLArrayObj(arr))
                vm.run()
                if(vm.state == VM.ThreadState.SUSPENDED){
                    eventFilter = if(vm.yieldValue is SLNil) null else vm.yieldValue?.value?.toString()
                }
            } catch (e: Exception) {
                close()
                LOG.error("Error running Sunlite VM", e)
                vm.printStacktrace(e.message.toString())
                return MachineResult.error(e)
            }
        }
        if(timeout.isHardAborted) {
            close()
            return MachineResult.TIMEOUT
        }
        if(vm?.state == VM.ThreadState.TERMINATED){
            return MachineResult.PAUSE
        }
        return MachineResult.OK
    }

    override fun printExecutionState(out: StringBuilder?) {

    }

    override fun close() {
        sunlite?.vm?.state = VM.ThreadState.TERMINATED
    }

    companion object {
        private val LOG: Logger = LoggerFactory.getLogger(SunliteMachine::class.java)
    }
}

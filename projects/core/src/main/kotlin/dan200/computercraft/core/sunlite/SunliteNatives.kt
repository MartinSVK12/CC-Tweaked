package dan200.computercraft.core.sunlite

import dan200.computercraft.api.lua.Coerced
import dan200.computercraft.core.apis.OSAPI
import dan200.computercraft.core.apis.TermAPI
import sunsetsatellite.sunlite.lang.Type
import sunsetsatellite.sunlite.vm.AnySLValue
import sunsetsatellite.sunlite.vm.DefaultNatives
import sunsetsatellite.sunlite.vm.Natives
import sunsetsatellite.sunlite.vm.NativesContainer
import sunsetsatellite.sunlite.vm.SLBool
import sunsetsatellite.sunlite.vm.SLForeignObject
import sunsetsatellite.sunlite.vm.SLInt
import sunsetsatellite.sunlite.vm.SLNativeFunction
import sunsetsatellite.sunlite.vm.SLNil
import sunsetsatellite.sunlite.vm.SLNumber
import sunsetsatellite.sunlite.vm.SLString
import sunsetsatellite.sunlite.vm.SLTuple
import sunsetsatellite.sunlite.vm.SLTupleObj
import sunsetsatellite.sunlite.vm.SLType
import sunsetsatellite.sunlite.vm.VM

object SunliteNatives : Natives {
    override fun registerNatives(consumer: NativesContainer) {
        DefaultNatives.registerCore(consumer)
        consumer.removeNative("exit")
        DefaultNatives.registerMath(consumer)
        DefaultNatives.registerString(consumer)
        DefaultNatives.registerReflect(consumer)
        DefaultNatives.registerSDK(consumer)
        registerOS(consumer)
        registerTerm(consumer)

        consumer.defineNative(object : SLNativeFunction("info", Type.NIL, arrayOf(Type.NULLABLE_ANY)) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val value = args[0]
                vm.sunlite.printInfo(if (value is SLString) value.value else value.toString())
                return SLNil
            }
        })
    }

    private fun registerTerm(consumer: NativesContainer) {
        consumer.defineNative(object : SLNativeFunction("rom::term::Term#write", Type.NIL, arrayOf(Type.NULLABLE_ANY)) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val value = args[0]
                val str = if (value is SLString) value.value else value.toString()
                val term = findApi<TermAPI>(vm)
                term?.write(Coerced(str))
                return SLNil
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::term::Term#scroll", Type.NIL, arrayOf(Type.INT)) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                vm.isType<Int>(args[0])?.let { term?.scroll(it) }
                return SLNil
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::term::Term#clear", Type.NIL) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                term?.clear()
                return SLNil
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::term::Term#clearLine", Type.NIL) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                term?.clearLine()
                return SLNil
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::term::Term#getTextColor", Type.INT) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                return SLInt(term?.textColour ?: 0)
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::term::Term#setTextColor", Type.NIL, arrayOf(Type.INT)) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                vm.isType<Int>(args[0])?.let { term?.textColour = it }
                return SLNil
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::term::Term#getBackgroundColor", Type.INT) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                return SLInt(term?.backgroundColour ?: 0)
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::term::Term#setBackgroundColor", Type.NIL, arrayOf(Type.INT)) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                vm.isType<Int>(args[0])?.let { term?.backgroundColour = it }
                return SLNil
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::term::Term#isColor", Type.BOOLEAN) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                return SLBool.of(term?.isColour ?: false)
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::term::Term#getCursorBlink", Type.BOOLEAN) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                return SLBool.of(term?.cursorBlink ?: false)
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::term::Term#setCursorBlink", Type.NIL, arrayOf(Type.BOOLEAN)) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                vm.isType<Boolean>(args[0])?.let { term?.cursorBlink = it }
                return SLNil
            }
        })
        consumer.defineNative(object : SLNativeFunction(
            "rom::term::Term#getSize",
            Type.ofTuple(listOf(Type.INT, Type.INT))) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                val tuple = SLTuple(vm, listOf(Type.INT, Type.INT))
                tuple.overwrite(term?.size?.map { SLInt(it as Int) }?.toTypedArray() ?: arrayOf(SLInt(0), SLInt(0)))
                return SLTupleObj(tuple)
            }
        })
        consumer.defineNative(object : SLNativeFunction(
            "rom::term::Term#getCursorPos",
            Type.ofTuple(listOf(Type.INT, Type.INT))) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                val tuple = SLTuple(vm, listOf(Type.INT, Type.INT))
                tuple.overwrite(term?.cursorPos?.map { SLInt(it as Int) }?.toTypedArray() ?: arrayOf(SLInt(0), SLInt(0)))
                return SLTupleObj(tuple)
            }
        })
        consumer.defineNative(object : SLNativeFunction(
            "rom::term::Term#setCursorPos",
            Type.NIL,
            arrayOf(Type.INT, Type.INT)) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val term = findApi<TermAPI>(vm)
                vm.isType<Int>(args[0])?.let { x -> vm.isType<Int>(args[1])?.let { y -> term?.setCursorPos(x, y) } }
                return SLNil
            }
        })
    }

    fun registerOS(consumer: NativesContainer){
        consumer.defineNative(object : SLNativeFunction("rom::os::OS#startTimer", Type.INT, arrayOf(Type.DOUBLE)) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val os = findApi<OSAPI>(vm) ?: return SLNil
                vm.isType<Double>(args[0])?.let { return SLInt(os.startTimer(it)) }
                return SLNil
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::os::OS#shutdown", Type.NIL) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val os = findApi<OSAPI>(vm) ?: return SLNil
                os.doShutdown()
                vm.state = VM.ThreadState.TERMINATED
                return SLNil
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::os::OS#reboot", Type.NIL) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val os = findApi<OSAPI>(vm) ?: return SLNil
                os.doReboot()
                vm.state = VM.ThreadState.TERMINATED
                return SLNil
            }
        })
    }

    inline fun <reified T> findApi(vm: VM): T? {
        val machine = (vm.globals["<machine>"] as SLForeignObject).value as SunliteMachine
        return machine.findApi<T>()
    }
}

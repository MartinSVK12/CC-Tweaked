package dan200.computercraft.core.sunlite

import dan200.computercraft.api.lua.Coerced
import dan200.computercraft.api.lua.LuaException
import dan200.computercraft.api.lua.ObjectArguments
import dan200.computercraft.core.apis.FSAPI
import dan200.computercraft.core.apis.OSAPI
import dan200.computercraft.core.apis.TermAPI
import dan200.computercraft.core.apis.handles.ReadHandle
import dan200.computercraft.core.apis.handles.WriteHandle
import sunsetsatellite.sunlite.lang.Type
import sunsetsatellite.sunlite.lang.Type.Companion.BOOLEAN
import sunsetsatellite.sunlite.lang.Type.Companion.BYTE
import sunsetsatellite.sunlite.lang.Type.Companion.NIL
import sunsetsatellite.sunlite.lang.Type.Companion.STRING
import sunsetsatellite.sunlite.vm.AnySLValue
import sunsetsatellite.sunlite.vm.DefaultNatives
import sunsetsatellite.sunlite.vm.DefaultNatives.makeNative
import sunsetsatellite.sunlite.vm.DefaultNatives.protectedFrom
import sunsetsatellite.sunlite.vm.DefaultNatives.stdlib
import sunsetsatellite.sunlite.vm.Natives
import sunsetsatellite.sunlite.vm.NativesContainer
import sunsetsatellite.sunlite.vm.SLArrayObj
import sunsetsatellite.sunlite.vm.SLBool
import sunsetsatellite.sunlite.vm.SLByte
import sunsetsatellite.sunlite.vm.SLClassInstance
import sunsetsatellite.sunlite.vm.SLField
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
import sunsetsatellite.sunlite.vm.VMExceptions
import java.io.File
import java.nio.ByteBuffer
import java.util.Optional
import kotlin.collections.set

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
        registerIO(consumer)

        consumer.defineNative(object : SLNativeFunction("info", Type.NIL, arrayOf(Type.NULLABLE_ANY)) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val value = args[0]
                vm.sunlite.printInfo(if (value is SLString) value.value else value.toString())
                return SLNil
            }
        })
    }

    fun registerTerm(consumer: NativesContainer) {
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

    fun registerIO(natives: NativesContainer) {
        natives.makeNative(
            stdlib("io::File#create"),
            BOOLEAN
        )
        {
                vm, args, typeArgs, receiver ->
            val fs = findApi<FSAPI>(vm)!!
            val path = SLClassInstance.getFieldValue<String>(receiver, "path")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                if(fs.exists(path)) return@makeNative SLBool.FALSE
                val open = fs.open(path, "w")
                if(open[0] == null){
                    vm.runtimeError(VMExceptions.IO_ERROR,open[1].toString())
                    return@makeNative SLBool.FALSE
                } else {
                    (open[0] as WriteHandle).close()
                }
                return@makeNative SLBool.TRUE
            }
            return@makeNative SLBool.FALSE
        }

        natives.makeNative(
            stdlib("io::File#createDir"),
            BOOLEAN, arrayOf(BOOLEAN))
        {
                vm, args, typeArgs, receiver ->
            val fs = findApi<FSAPI>(vm)!!
            val path = SLClassInstance.getFieldValue<String>(receiver, "path")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                fs.makeDir(path)
                return@makeNative SLBool.TRUE
            }
            return@makeNative SLBool.FALSE
        }

        natives.makeNative(
            stdlib("io::File#parent"),
            Type.nullable(STRING)
        )
        {
                vm, args, typeArgs, receiver ->
            val path = SLClassInstance.getFieldValue<String>(receiver, "path")

            return@makeNative SLString(File(path).parent ?: return@makeNative SLNil)
        }

        natives.makeNative(
            stdlib("io::File#exists"),
            BOOLEAN
        )
        {
                vm, args, typeArgs, receiver ->
            val fs = findApi<FSAPI>(vm)!!
            val path = SLClassInstance.getFieldValue<String>(receiver, "path")

            return@makeNative SLBool.of(fs.exists(path))
        }

        natives.makeNative(
            stdlib("io::File#isDir"),
            BOOLEAN
        )
        {
                vm, args, typeArgs, receiver ->
            val fs = findApi<FSAPI>(vm)!!
            val path = SLClassInstance.getFieldValue<String>(receiver, "path")

            return@makeNative SLBool.of(fs.isDir(path))
        }

        natives.makeNative(
            stdlib("io::File#isFile"),
            BOOLEAN
        )
        {
                vm, args, typeArgs, receiver ->
            val fs = findApi<FSAPI>(vm)!!
            val path = SLClassInstance.getFieldValue<String>(receiver, "path")

            return@makeNative SLBool.of(!fs.isDir(path))
        }

        natives.makeNative(
            stdlib("io::File#delete"),
            BOOLEAN
        )
        {
                vm, args, typeArgs, receiver ->
            val fs = findApi<FSAPI>(vm)!!
            val path = SLClassInstance.getFieldValue<String>(receiver, "path")

            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                fs.delete(path)
                return@makeNative SLBool.of(true)
            }

            return@makeNative SLBool.of(false)
        }

        natives.makeNative(
            stdlib("io::File#move"),
            BOOLEAN, arrayOf(STRING)
        )
        {
                vm, args, typeArgs, receiver ->
            val fs = findApi<FSAPI>(vm)!!
            val path = SLClassInstance.getFieldValue<String>(receiver, "path")

            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                fs.move(path, args[0].value as String)
                SLClassInstance.setFieldValue(receiver, "path", args[0].copy())
                return@makeNative SLBool.of(true)
            }

            return@makeNative SLBool.of(false)
        }

        natives.makeNative(
            stdlib("io::File#list"),
            Type.ofArray(STRING))
        {
                vm, args, typeArgs, receiver ->
            val fs = findApi<FSAPI>(vm)!!
            val path = SLClassInstance.getFieldValue<String>(receiver, "path")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR){
                val paths = fs.list(path).toTypedArray()
                return@makeNative SLArrayObj.of(vm, STRING, *paths)
            }
            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileInputStream#open"),
            NIL, arrayOf(Type.ofObject(stdlib("io::File"))))
        {
                vm, args, typeArgs, receiver ->
            val fs = findApi<FSAPI>(vm)!!
            val stream = receiver!!.value as SLClassInstance
            val path = SLClassInstance.getFieldValue<String>(args[0], "path")

            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                val open = fs.open(path, "rb")
                if(open[0] == null){
                    vm.runtimeError(VMExceptions.IO_ERROR,open[1].toString())
                    return@makeNative SLNil
                } else {
                    stream.fields["<stream>"] = SLField(Type.UNKNOWN, SLForeignObject(open[0] as ReadHandle))
                }
            }

            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileInputStream#close"),
            NIL
        )
        {
                vm, args, typeArgs, receiver ->
            val ccHandle = SLClassInstance.getFieldValue<ReadHandle>(receiver, "<stream>")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                ccHandle.close()
                (receiver!!.value as SLClassInstance).fields["closed"]!!.value = SLBool.TRUE
            }
            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileInputStream#read0"),
            Type.nullable(BYTE))
        {
                vm, args, typeArgs, receiver ->
            val ccHandle = SLClassInstance.getFieldValue<ReadHandle>(receiver, "<stream>")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                val byte = ccHandle.read(Optional.empty()) ?: return@makeNative SLNil
                return@makeNative SLByte(byte[0] as Byte)
            }
            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileOutputStream#open"),
            NIL, arrayOf(Type.ofObject(stdlib("io::File"))))
        {
                vm, args, typeArgs, receiver ->
            val fs = findApi<FSAPI>(vm)!!
            val stream = receiver!!.value as SLClassInstance
            val path = SLClassInstance.getFieldValue<String>(args[0], "path")

            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                val open = fs.open(path, "wb")
                if(open[0] == null){
                    vm.runtimeError(VMExceptions.IO_ERROR,open[1].toString())
                    return@makeNative SLNil
                } else {
                    stream.fields["<stream>"] = SLField(Type.UNKNOWN, SLForeignObject(open[0] as WriteHandle))
                }
            }

            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileOutputStream#close"),
            NIL
        )
        {
                vm, args, typeArgs, receiver ->
            val ccHandle = SLClassInstance.getFieldValue<WriteHandle>(receiver, "<stream>")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                ccHandle.close()
                (receiver!!.value as SLClassInstance).fields["closed"]!!.value = SLBool.TRUE
            }
            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileOutputStream#write"),
            NIL, arrayOf(BYTE))
        {
                vm, args, typeArgs, receiver ->
            val ccHandle = SLClassInstance.getFieldValue<WriteHandle>(receiver, "<stream>")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                ccHandle.write(ObjectArguments((args[0] as SLNumber).value.toByte()))
                return@makeNative SLNil
            }
            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileReader#open"),
            NIL, arrayOf(Type.ofObject(stdlib("io::File"))))
        {
                vm, args, typeArgs, receiver ->
            val fs = findApi<FSAPI>(vm)!!
            val stream = receiver!!.value as SLClassInstance
            val path = SLClassInstance.getFieldValue<String>(args[0], "path")

            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                val open = fs.open(path, "r")
                if(open[0] == null){
                    vm.runtimeError(VMExceptions.IO_ERROR,open[1].toString())
                    return@makeNative SLNil
                } else {
                    stream.fields["<stream>"] = SLField(Type.UNKNOWN, SLForeignObject(open[0] as ReadHandle))
                }
            }

            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileReader#close"),
            NIL
        )
        {
                vm, args, typeArgs, receiver ->
            val ccHandle = SLClassInstance.getFieldValue<ReadHandle>(receiver, "<stream>")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                ccHandle.close()
                (receiver!!.value as SLClassInstance).fields["closed"]!!.value = SLBool.TRUE
            }
            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileReader#read0"),
            Type.nullable(STRING))
        {
                vm, args, typeArgs, receiver ->
            val ccHandle = SLClassInstance.getFieldValue<ReadHandle>(receiver, "<stream>")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                val arr = ccHandle.read(Optional.empty()) ?: return@makeNative SLNil
                when(arr[0]) {
                    is ByteBuffer -> {
                        return@makeNative SLString((arr[0] as ByteBuffer).array().decodeToString())
                    }
                    is String -> {
                        return@makeNative SLString(arr[0] as String)
                    }
                    is ByteArray -> {
                        return@makeNative SLString((arr[0] as ByteArray).decodeToString())
                    }
                    null -> return@makeNative SLNil
                }
            }
            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileReader#readLine0"),
            Type.nullable(STRING))
        {
                vm, args, typeArgs, receiver ->
            val ccHandle = SLClassInstance.getFieldValue<ReadHandle>(receiver, "<stream>")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                val arr = ccHandle.readLine(Optional.empty()) ?: return@makeNative SLNil
                when(arr[0]) {
                    is String -> {
                        return@makeNative SLString(arr[0] as String)
                    }
                    is ByteArray -> {
                        return@makeNative SLString((arr[0] as ByteArray).decodeToString())
                    }
                    null -> return@makeNative SLNil
                }
            }
            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileReader#readAllLines0"),
            Type.nullable(Type.ofArray(STRING)))
        {
                vm, args, typeArgs, receiver ->
            val ccHandle = SLClassInstance.getFieldValue<ReadHandle>(receiver, "<stream>")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                val lines = mutableListOf<String>()
                var arr = ccHandle.readLine(Optional.empty()) ?: return@makeNative SLNil
                while(arr[0] != null) {
                    when(arr[0]) {
                        is String -> {
                            lines.add(arr[0] as String)
                        }
                        is ByteArray -> {
                            lines.add((arr[0] as ByteArray).decodeToString())
                        }
                    }
                    arr = ccHandle.readLine(Optional.empty()) ?: break
                }
                return@makeNative SLArrayObj.of(vm, STRING, *lines.toTypedArray())
            }
            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileWriter#open"),
            NIL, arrayOf(Type.ofObject(stdlib("io::File"))))
        {
                vm, args, typeArgs, receiver ->
            val fs = findApi<FSAPI>(vm)!!
            val stream = receiver!!.value as SLClassInstance
            val path = SLClassInstance.getFieldValue<String>(args[0], "path")

            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                val open = fs.open(path, "w")
                if(open[0] == null){
                    vm.runtimeError(VMExceptions.IO_ERROR,open[1].toString())
                    return@makeNative SLNil
                } else {
                    stream.fields["<stream>"] = SLField(Type.UNKNOWN, SLForeignObject(open[0] as WriteHandle))
                }
            }

            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileWriter#close"),
            NIL
        )
        {
                vm, args, typeArgs, receiver ->
            val ccHandle = SLClassInstance.getFieldValue<WriteHandle>(receiver, "<stream>")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                ccHandle.close()
                (receiver!!.value as SLClassInstance).fields["closed"]!!.value = SLBool.TRUE
            }
            return@makeNative SLNil
        }

        natives.makeNative(
            stdlib("io::FileWriter#write0"),
            NIL, arrayOf(STRING))
        {
                vm, args, typeArgs, receiver ->
            val ccHandle = SLClassInstance.getFieldValue<WriteHandle>(receiver, "<stream>")
            protectedFrom<LuaException>(vm, VMExceptions.IO_ERROR) {
                ccHandle.write(ObjectArguments(args[0].value as String))
                return@makeNative SLNil
            }
            return@makeNative SLNil
        }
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
                vm.terminate()
                return SLNil
            }
        })
        consumer.defineNative(object : SLNativeFunction("rom::os::OS#reboot", Type.NIL) {
            override fun call(vm: VM, args: Array<AnySLValue>, typeArgs: Array<SLType>, receiver: AnySLValue?): AnySLValue {
                val os = findApi<OSAPI>(vm) ?: return SLNil
                os.doReboot()
                vm.terminate()
                return SLNil
            }
        })
    }

    inline fun <reified T> findApi(vm: VM): T? {
        val machine = (vm.globals["<machine>"] as SLForeignObject).value as SunliteMachine
        return machine.findApi<T>()
    }
}

package dan200.computercraft.core.sunlite

import dan200.computercraft.api.lua.ILuaAPI
import dan200.computercraft.core.apis.IAPIEnvironment

class SunliteAPI(val env: IAPIEnvironment): ILuaAPI {
    override fun getNames(): Array<out String> {
        return arrayOf()
    }
}

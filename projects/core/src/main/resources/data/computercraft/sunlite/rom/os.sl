module rom::os;

class OS {
    static func version(): String {
        return "Sunlite 1.0";
    }
    static native func startTimer(time: Double): Int
    static native func shutdown()
    static native func reboot()
    static func pullEventRaw(filter: String): Any? {
        return yield(filter);
    }
    static func pullEvent(filter: String): Any? {
        val event := OS.pullEventRaw(filter);
        if(event[1] == "terminate"){
            throw Exception("Terminated.");
        }
        return event;
    }
    static func run() {

    }
}

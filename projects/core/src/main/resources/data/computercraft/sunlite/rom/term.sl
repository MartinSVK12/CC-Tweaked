module rom::term;

class Term {
    static native func write(s: String)
    static native func scroll(y: Int)
    static native func getCursorPos(): Tuple<Int, Int>
    static native func setCursorPos(x: Int, y: Int)
    static native func getCursorBlink(): Boolean
    static native func setCursorBlink(blink: Boolean)
    static native func getSize(): Tuple<Int, Int>
    static native func clear()
    static native func clearLine()
    static native func getTextColor(): Int
    static native func setTextColor(color: Int)
    static native func getBackgroundColor(): Int
    static native func setBackgroundColor(color: Int)
    static native func isColor(): Boolean
}

import OS from rom::os;
import Term from rom::term;
import Shell from rom::shell;
import Keys from rom::key;
import (InputStream, OutputStream, File, FileInputStream, FileOutputStream, Reader, FileReader) from std::io;
import (List, ArrayList, ListIterator) from std::list;
import IntRange from std::range;

func sleep(time: Double) {
    val t: Int = OS.startTimer(time);
    var param: Any? = nil;
    while(t != param){
        param = (OS.pullEvent("timer")[1] as Array)[1];
    }
}

func write(value: Any?): Int {
    var w: Int = 0;
    var h: Int = 0;
    var x: Int = 0;
    var y: Int = 0;
    (w,h) = Term.getSize();
    (x,y) = Term.getCursorPos();
    var linesPrinted: Int = 0;
    var s := str(value);

    while(s.len() > 0){
        val whitespace := s.find("^[ \t]+");
        if (whitespace != nil) {
            Term.write(whitespace);
            (x, y) = Term.getCursorPos();
            s = s.sub(whitespace.len(), s.len());
        }

        val nL := s.find("^\n");
        if (nL != nil) {
            if(y + 1 <= h) {
                Term.setCursorPos(1, y+1);
            } else {
                Term.setCursorPos(1, h);
                Term.scroll(1);
            }
            (x, y) = Term.getCursorPos();
            linesPrinted++;
            s = s.sub(1, s.len());
        }

        var text := s.find("^[^ \t\n]+");
        if (text != nil) {
            s = s.sub(text.len(),s.len());
            if(text.len() > w){
                while(text.len() > 0) {
                    if(x > w) {
                        if(y + 1 <= h) {
                            Term.setCursorPos(1, y+1);
                        } else {
                            Term.setCursorPos(1, h);
                            Term.scroll(1);
                        }
                        (x, y) = Term.getCursorPos();
                        linesPrinted++;
                    }
                    Term.write(text);
                    text = text.sub((w - x) + 2, text.len()) as String?;
                    (x, y) = Term.getCursorPos();
                }
            } else {
                if(x + text.len() - 1 > w) {
                    if(y + 1 <= h) {
                        Term.setCursorPos(1, y+1);
                    } else {
                        Term.setCursorPos(1, h);
                        Term.scroll(1);
                    }
                    (x, y) = Term.getCursorPos();
                    linesPrinted++;
                }
                Term.write(text);
                (x, y) = Term.getCursorPos();
            }
        }
    }
    return linesPrinted;
}

func read(replaceChar: String): String {
    Term.setCursorBlink(true);

    var line := "";
    var pos := 0;

    if(replaceChar != ""){
        replaceChar = replaceChar.sub(0,1);
    }

    var w: Int = 0;
    var h: Int = 0;
    var sx: Int = 0;
    var sy: Int = 0;
    (w,h) = Term.getSize();
    (sx,sy) = Term.getCursorPos();

    var scrollPos := 0;

    while(true){
        var event: Array<Any?> = OS.pullEvent(nil)[1] as Array<Any?>;
        var name: String = event[0] as String;
        var param: Any? = event[1] as Any?;
        if(name == "char") {
            line = line + str(chr(param[0]));
            pos++;
            if(sx + pos >= w) {
                scrollPos = (sx + pos) - w;
            }

            Term.setCursorPos(sx, sy);
            Term.write(" ".repeat(w - sx + 1,""));
            Term.setCursorPos(sx, sy);
            if(replaceChar != ""){
                Term.write(replaceChar.repeat(line.len()-scrollPos,""));
            } else {
                Term.write(line.sub(scrollPos, line.len()));
            }
            Term.setCursorPos(sx + pos - scrollPos, sy);
        } else if(name == "key") {
            if(param == Keys.ENTER){ // enter
                break;
            } else if(param == Keys.BACKSPACE){ // backspace
                if(pos > 0){
                    line = line.sub(0,line.len()-1);
                    pos--;
                    if(sx + pos >= w) {
                        scrollPos = (sx + pos) - w;
                    }

                    Term.setCursorPos(sx, sy);
                    Term.write(" ".repeat(w - sx + 1,""));
                    Term.setCursorPos(sx, sy);
                    if(replaceChar != ""){
                        Term.write(replaceChar.repeat(line.len()-scrollPos,""));
                    } else {
                        Term.write(line.sub(scrollPos, line.len()));
                    }
                    Term.setCursorPos(sx + pos - scrollPos, sy);
                }
            }
        }
    }
    Term.setCursorBlink(false);
    return line;
}

func print(s: Any?){
    write(s);
    write("\n");
}

func printError(s: Any?){
    var oldColor: Int = 0;
    if(Term.isColor()){
        oldColor = Term.getTextColor();
        Term.setTextColor(16384);
    }
    print(s);
    if(Term.isColor()){
        Term.setTextColor(oldColor);
    }
}

try {
    Shell().start();
} catch(e) {
    printError(e.getStacktrace());
}

Term.setCursorBlink(false);
sleep(1);

//print("No operating system found.");
//func listen() {
//    while(true) {
//        var event := OS.pullEvent(nil);
//        print(str(event[1]));
//    }
//}
//listen();

OS.shutdown();

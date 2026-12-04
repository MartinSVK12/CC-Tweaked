import Shell from rom::shell;
import (File, Reader, Writer, FileReader, FileWriter) from std::io;
import Term from rom::term;
import Colors from rom::color;
import (List, ArrayList, ListIterator) from std::list;
import IntRange from std::range;
import Keys from rom::key;
import OS from rom::os;
use rom::edit::Editor as Editor;

module rom::edit {
    class Editor {
        var file: File;
        var w: Int = Term.getSize()[0];
        var h: Int = Term.getSize()[1];
        var x: Int = 0;
        var y: Int = 0;
        var scrollX: Int = 0;
        var scrollY: Int = 0;
        var offsetX: Int = 0;
        //fixme:
        //var (w: Int, h: Int) = Term.getSize();
        //var (x: Int, y: Int) = (1,1);
        //var (scrollX: Int, scrollY: Int) = (0,0);
        var menu: Boolean = false;
        var menuItem: Int = 1;
        var status: String = "";
        var lines: List<String> = ArrayList(<String>);
        var menuItems: List<Tuple<String,Function>> = ArrayList(<Tuple<String,Function>>);
        var running: Boolean = true;

        init() {
            menuItems.add(("Save",this.saveFile));
            menuItems.add(("Exit",this.exit));
            if(sizeOf(Shell.args) > 1){
                val path := Shell.args[1];
                this.file = File(path);
                if(this.file.exists() and this.file.isDir()){
                    throw Exception("Cannot edit a directory");
                }
            } else {
                val path := "/rom/programs/edit.sl";
                this.file = File(path);
                if(this.file.exists() and this.file.isDir()){
                    throw Exception("Cannot edit a directory");
                }
                //throw Exception("Usage: edit <path>");
            }
        }

        func exit(){
            this.running = false;
        }

        func saveFile(){
            if(save()){
                setStatus("Saved to ${this.file.path}");
            } else {
                setStatus("Access denied");
            }
        }

        func setStatus(text: String){
            this.status = text;
            redrawMenu();
        }

        func save(): Boolean {
            try {
                FileWriter(this.file).useAndClose(
                    func(s: FileWriter){
                        this.lines.forEach(func(line: String){s.write(line+"\n");});
                    }
                );
                return true;
            } catch(e){}
            return false;
        }

        func load(): Editor {
            this.lines.clear();

            if(this.file.exists()){
                FileReader(this.file).useAndClose(
                    func(s: FileReader){
                        var line: String? = s.readLine();
                        while(line != nil){
                            this.lines.add(line as String);
                            line = s.readLine();
                        }
                    }
                );
            } else {
                this.lines.add("");
            }
            return this;
        }

        func redrawMenu(){
            Term.setCursorPos(1,h);
            Term.clearLine();
            Term.setTextColor(Colors.ORANGE);
            if(!menu){
                Term.write(status);
            } else {
                for(var i: Int = 0; i < menuItems.size(); i++){
                    if(i == this.menuItem){
                        Term.write("[${this.menuItems.get(i)[0]}]");
                    } else {
                        Term.write(" ${this.menuItems.get(i)[0]} ");
                    }
                }
            }
            var pos := str(this.w)+":"+str(this.h);
            //pos = pos + " " + str(this.scrollX)+":"+str(this.scrollY);
            pos = pos + " " + str(this.x)+":"+str(this.y);
            Term.setCursorPos(w-pos.len(),h);
            Term.write(pos);
            Term.setTextColor(Colors.WHITE);
            setCursor(this.x,this.y);
        }

        func redrawText(){
            Term.setTextColor(Colors.WHITE);
            offsetX = str(this.lines.size()-1).len()+2;
            foreach(var ly: Int in IntRange(0, this.h-1)){
                Term.setCursorPos(1, ly+1);
                Term.clearLine();

                val line := this.lines.getOrNull(ly + this.scrollY);
                if(line != nil) {
                    Term.setTextColor(Colors.GRAY);
                    Term.write(str(ly + this.scrollY));
                    Term.setTextColor(Colors.WHITE);
                    Term.write(" ".repeat(offsetX,""));
                    Term.setCursorPos(offsetX, ly+1);
                    Term.write(line.sub(min(line.len(),max(0,scrollX)) as Int, line.len()));
                }
            }
            Term.setCursorPos( this.x+1 - this.scrollX, this.y+1 - this.scrollY );
        }

        func redrawLine(){
            val line := this.lines.getOrNull(this.y);
            Term.setCursorPos( 1 - this.scrollX, this.y+1 - this.scrollY );
            Term.clearLine();
            if(line != nil) {
                Term.setTextColor(Colors.GRAY);
                Term.write(str(this.y + this.scrollY));
                Term.setTextColor(Colors.WHITE);
                Term.write(" ".repeat(offsetX,""));
                Term.setCursorPos(offsetX, this.y+1);
                Term.write(line.sub(min(line.len(),max(0,scrollX)) as Int, line.len()));
            }
            Term.setCursorPos( this.x+1 - this.scrollX, this.y+1 - this.scrollY );
        }

        func setCursor(cx: Int, cy: Int){
            var screenX: Int = cx - this.scrollX;
            var screenY: Int = cy - this.scrollY;

            var redraw: Boolean = false;

            if (screenX < 0) {
                this.scrollX = max(0,cx - 1) as Int;
                screenX = 0;
                redraw = true;
            } else if (screenX > (this.w - offsetX)) {
                this.scrollX = max(0,cx - (this.w - offsetX)) as Int;
                screenX = this.w;
                redraw = true;
            }

            if (screenY < 0){
                this.scrollY = cy;
                screenY = 0;
                redraw = true;
            } else if (screenY > this.h-1) {
                this.scrollY = cy - (this.h-1);
                screenY = this.h-1;
                redraw = true;
            }

            if(redraw) redrawText();
            Term.setCursorPos(screenX+offsetX, screenY+1);
        }

        func run(){
            redrawText();
            setStatus("Press Ctrl to access menu");
            while(this.running){
                var event: Array<Any?> = OS.pullEvent(nil)[1] as Array<Any?>;
                var name: String = event[0] as String;
                var param: Any? = event[1] as Any?;
                if(name == "key") {
                    match(param){
                        Keys.UP: {
                            if(!this.menu){
                                if(this.y > 0){
                                    this.y--;
                                    this.x = min(this.x, max(0,this.lines.get(this.y).len())) as Int;
                                    setCursor(this.x,this.y);
                                }
                            }
                        }
                        Keys.DOWN: {
                            if(!this.menu){
                                if(this.y < this.lines.size()-1){
                                    this.y++;
                                    this.x = min(this.x, max(0,this.lines.get(this.y).len())) as Int;
                                    setCursor(this.x,this.y);
                                }
                            }
                        }
                        Keys.LEFT: {
                            if(!this.menu){
                                if(this.x > 0){
                                    this.x--;
                                    setCursor(this.x,this.y);
                                }
                            } else {
                                menuItem--;
                                if(menuItem < 0){
                                    menuItem = this.menuItems.size()-1;
                                }
                            }
                        }
                        Keys.RIGHT: {
                            if(!this.menu){
                                if(this.x < this.lines.get(this.y).len()){
                                    this.x++;
                                    setCursor(this.x,this.y);
                                }
                            } else {
                                menuItem++;
                                if(menuItem >= this.menuItems.size()){
                                    menuItem = 0;
                                }
                            }
                        }
                        Keys.BACKSPACE: {
                            if(!this.menu){ //remove char
                                if(this.x > 0){
                                    val line := this.lines.get(this.y);
                                    this.lines.set(this.y, line.sub(0,this.x-1)+line.sub(min(this.x,line.len()) as Int,line.len()));
                                    redrawLine();
                                    this.x--;
                                    setCursor(this.x,this.y);
                                } else if(y > 0){ //remove newline
                                    val prevLine := this.lines.get(this.y-1).len();
                                    this.lines.set(this.y-1, this.lines.get(this.y-1)+this.lines.get(this.y));
                                    this.lines.removeAt(this.y);
                                    redrawText();

                                    this.x = prevLine;
                                    this.y--;
                                    setCursor(this.x,this.y);
                                }
                            }
                        }
                        Keys.ENTER: {
                            if(!this.menu){
                                val line := lines.get(this.y);
                                this.lines.set(this.y,line.sub(0,this.x));
                                this.lines.insert(this.y+1, line.sub(this.x, line.len()));
                                redrawText();

                                this.x = 0;
                                this.y++;
                                setCursor(this.x,this.y);
                            } else {
                                this.menuItems.get(this.menuItem)[1]();
                                menu = false;
                                Term.setCursorBlink(true);
                            }
                        }
                        Keys.LEFT_CTRL, Keys.RIGHT_CTRL: {
                            menu = !menu;
                            if(menu) {
                                Term.setCursorBlink(false);
                                menuItem = 0;
                            } else {
                                Term.setCursorBlink(true);
                            }
                        }
                    }
                } else if(name == "char") {
                    if(!this.menu){
                        val c := chr(param[0]) as String;
                        val line: String = this.lines.get(this.y);
                        this.lines.set(this.y,line.sub(0,this.x)+c+line.sub(min(this.x,line.len()) as Int,line.len()));
                        redrawLine();
                        this.x = this.x + c.len();
                        setCursor(this.x,this.y);
                    }
                }
                redrawMenu();
            }
        }
    }
}

Term.clear();
Term.setCursorPos(1,1);
Term.setCursorBlink(true);

try {
    Editor().load().run();
} catch(e) {
    printError(e.getStacktrace());
    return;
}

Term.clear();
Term.setCursorPos(1,1);
Term.setCursorBlink(false);

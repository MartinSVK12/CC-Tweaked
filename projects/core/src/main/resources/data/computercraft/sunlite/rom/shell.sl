module rom::shell;
import OS from rom::os;
import Term from rom::term;
import Colors from rom::color;
import Compiler from sunlite::sdk::compiler;

class Shell {
    func run(){
        Term.setTextColor(Colors.ORANGE);
        print(OS.version());
        Term.setTextColor(Colors.WHITE);
        while(true) {
            Term.write("> ");
            val s := read("");
            print("\n");
            val r := Compiler.compileFile(s,arrayOf(<String>"/out/rom","/out/sunlite","."));
            if(r is Array<String>){
                foreach(var err: String in (r as Array<String>)){
                    printError(err);
                }
            } else if(r is Array<Byte>){
                val code := r as Array<Byte>;
                val program: Function? = load(code);
                try {
                    if(program != nil) program();
                } catch (e) {
                    printError(e.getStacktrace());
                    //printError(sizeOf(e.stacktrace));
                }
            }
        }
    }
}

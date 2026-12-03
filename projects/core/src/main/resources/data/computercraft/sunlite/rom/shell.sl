module rom::shell;
import OS from rom::os;
import Term from rom::term;
import Colors from rom::color;
import Compiler from sunlite::sdk::compiler;

class Shell {

    static var args: Array<String> = arrayOf(<String>);
    static var aliases: Table<String,String> = emptyTable(<String,String>);
    static var currentDir: String = "";

    static init {
        Shell.aliases["ls"] = "/rom/programs/ls.sl";
        Shell.aliases["cd"] = "/rom/programs/cd.sl";
        Shell.aliases["edit"] = "/rom/programs/edit.sl";
        Shell.aliases["clear"] = "/rom/programs/clear.sl";
    }

    func run(){
        Term.setTextColor(Colors.ORANGE);
        print(OS.version());
        Term.setTextColor(Colors.WHITE);
        while(true) {
            Term.setTextColor(Colors.ORANGE);
            Term.write(currentDir+"> ");
            Term.setTextColor(Colors.WHITE);
            val input := read("");
            args = input.split(" ",0);
            var s := args[0];
            if(aliases[s] != nil){
                s = aliases[s];
            } else {
                s = currentDir+"/"+s;
            }
            print("");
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

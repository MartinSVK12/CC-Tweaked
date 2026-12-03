import Shell from rom::shell;
import File from std::io;
import Term from rom::term;
import Colors from rom::color;

var path := ".";
if(sizeOf(Shell.args) > 1){
    path = Shell.args[1];
}

foreach(var file: String in File(Shell.currentDir+"/"+path).list()){
    if(File(Shell.currentDir+"/"+path+"/"+file).isDir()){
        Term.setTextColor(Colors.LIME);
    }
    print(file);
    Term.setTextColor(Colors.WHITE);
}


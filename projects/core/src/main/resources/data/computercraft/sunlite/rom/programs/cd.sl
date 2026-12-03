import Shell from rom::shell;
import File from std::io;

var path := "";
if(sizeOf(Shell.args) > 1){
    path = Shell.args[1];
}

if(File(path).exists()) Shell.currentDir = path;

import Shell from rom::shell;
import File from std::io;

var path := "";
var dest := "";
if(sizeOf(Shell.args) > 2){
    path = Shell.args[1];
    dest = Shell.args[2];
} else {
    return;
}

File(path).move(dest);

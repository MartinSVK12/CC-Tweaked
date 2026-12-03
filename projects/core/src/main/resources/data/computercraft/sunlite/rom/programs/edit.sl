import Shell from rom::shell;
import File from std::io;
import Term from rom::term;
import Colors from rom::color;

var path := "";
if(sizeOf(Shell.args) > 1){
    path = Shell.args[1];
}

Term.clear();
Term.setCursorPos(1,1);

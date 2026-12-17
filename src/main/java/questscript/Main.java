package questscript;

import questscript.parser.Frontend;
import questscript.parser.QuestScriptSyntaxException;

import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws Exception {
        try {
            var program = Frontend.parseFile(Path.of(args[0]));
            System.out.println("OK: " + program.statements().size() + " comandos de nível superior");
        } catch (QuestScriptSyntaxException e) {
            System.err.printf("%s:%d:%d: erro de sintaxe: %s%n", args[0], e.line(), e.col(), e.getMessage());
            System.exit(1);
        }
    }
}
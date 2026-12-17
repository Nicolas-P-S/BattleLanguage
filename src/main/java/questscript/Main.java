package questscript;

import questscript.parser.Frontend;
import questscript.parser.QuestScriptSyntaxException;
import questscript.semantic.SemanticAnalyzer;

import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("uso: Main <arquivo.qs>");
            System.exit(2);
        }
        String file = args[0];
        try {
            // 1) léxico + sintático
            var program = Frontend.parseFile(Path.of(file));
            System.out.println("Sintaxe: OK (" + program.statements().size() + " comandos de nível superior)");

            // 2) semântico
            var errors = new SemanticAnalyzer().analyze(program);
            if (!errors.isEmpty()) {
                errors.forEach(e -> System.err.println(file + ": " + e.formatted()));
                System.err.println(errors.size() + " erro(s) semântico(s)");
                System.exit(1);
            }
            System.out.println("Semântica: OK");

            // 3) interpretador entra aqui
        } catch (QuestScriptSyntaxException e) {
            System.err.printf("%s:%d:%d: erro de sintaxe: %s%n", file, e.line(), e.col(), e.getMessage());
            System.exit(1);
        }
    }
}

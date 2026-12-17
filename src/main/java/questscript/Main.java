package questscript;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Scanner;

import questscript.errors.CompileError;
import questscript.interpreter.Interpreter;
import questscript.parser.Frontend;
import questscript.parser.QuestScriptSyntaxException;
import questscript.semantic.SemanticAnalyzer;

public class Main {

    public static void main(String[] args) {
        if (args.length > 1) {
            printUsage(System.err);
            System.exit(2);
        }
        if (args.length == 1) {
            if (runScript(args[0], System.out, System.err) != 0) System.exit(1);
            return;
        }
        runInteractive(new Scanner(System.in), System.out, System.err);
    }

    static void runInteractive(Scanner input, PrintStream output, PrintStream errors) {
        output.println("=== BattleLanguage: QuestScript ===");
        while (input.hasNextLine()) {
            output.println();
            output.println("1. Executar exemplo: combate simples");
            output.println("2. Executar exemplo: chefe");
            output.println("3. Carregar arquivo .qs");
            output.println("0. Sair");
            output.print("> ");

            String choice = input.nextLine().trim();
            switch (choice) {
                case "1" -> runScript("examples/simple_battle.qs", output, errors);
                case "2" -> runScript("examples/boss_while.qs", output, errors);
                case "3" -> {
                    output.print("Caminho do arquivo .qs: ");
                    if (!input.hasNextLine()) return;
                    String path = input.nextLine().trim();
                    if (path.isEmpty()) {
                        errors.println("O caminho do arquivo não pode ficar vazio.");
                    } else {
                        runScript(path, output, errors);
                    }
                }
                case "0" -> {
                    output.println("Até a próxima!");
                    return;
                }
                default -> errors.println("Opção inválida. Escolha 0, 1, 2 ou 3.");
            }
        }
    }

    static int runScript(String file, PrintStream output, PrintStream errors) {
        final Path path;
        try {
            path = Path.of(file);
        } catch (InvalidPathException e) {
            errors.println("Caminho inválido: " + file);
            return 1;
        }

        output.println();
        output.println("Arquivo: " + path);
        try {
            var program = Frontend.parseFile(path);
            output.println("Sintaxe: OK");

            var semanticErrors = new SemanticAnalyzer().analyze(program);
            if (!semanticErrors.isEmpty()) {
                semanticErrors.forEach(error -> errors.println(path + ": " + error.formatted()));
                errors.println(semanticErrors.size() + " erro(s) semântico(s).");
                return 1;
            }
            output.println("Semântica: OK");
            output.println("--- Batalha ---");

            var result = new Interpreter(output).execute(program);
            printResult(result, output);
            return 0;
        } catch (QuestScriptSyntaxException e) {
            errors.printf("%s:%d:%d: erro de sintaxe: %s%n", path, e.line(), e.col(), e.getMessage());
            return 1;
        } catch (CompileError e) {
            errors.printf("%s: %s%n", path, e.formatted());
            return 1;
        } catch (IOException e) {
            errors.println("Não foi possível ler o arquivo " + path + ": " + e.getMessage());
            return 1;
        }
    }

    private static void printResult(Interpreter.ExecutionResult result, PrintStream output) {
        output.println("--- Resultado ---");
        if (result.gameOver()) {
            output.printf("GAME OVER: %s chegou a 0 HP.%n", result.playerName());
        } else {
            output.println("Execução concluída.");
        }
        for (Map.Entry<String, Interpreter.CharacterSnapshot> entry : result.characters().entrySet()) {
            var character = entry.getValue();
            String role = character.player() ? " (jogador)" : "";
            output.printf("- %s%s: %d/%d HP%n",
                    entry.getKey(), role, character.hp(), character.maxHp());
        }
    }

    private static void printUsage(PrintStream errors) {
        errors.println("uso: Main [arquivo.qs]");
        errors.println("Sem argumentos, abre o menu interativo.");
    }
}

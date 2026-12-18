package questscript;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Scanner;

import questscript.errors.CompileError;
import questscript.interpreter.Interpreter;
import questscript.parser.Frontend;
import questscript.parser.QuestScriptSyntaxException;
import questscript.semantic.SemanticAnalyzer;
import questscript.ast.AstPrinter;

public class Main {

    private static final String GREEN = "\033[32m";
    private static final String RED = "\033[31m";
    private static final String CYAN = "\033[36m";
    private static final String RESET = "\033[0m";

    public static void main(String[] args) {
        if (args.length > 1) {
            printUsage(System.err);
            System.exit(2);
        }

        if (args.length == 1) {
            if (runScript(args[0], System.out, System.err, false, false) != 0) {
                System.exit(1);
            }
            return;
        }

        runInteractive(new Scanner(System.in), System.out, System.err);
    }

    static void runInteractive(
            Scanner input,
            PrintStream output,
            PrintStream errors) {

        output.println(CYAN);
        output.println("╔══════════════════════════════════════╗");
        output.println("║           QUESTSCRIPT                ║");
        output.println("║        BATTLE LANGUAGE               ║");
        output.println("╚══════════════════════════════════════╝");
        output.println(RESET);

        while (input.hasNextLine()) {
            output.println();
            output.println("1. Executar exemplo: combate simples");
            output.println("2. Executar exemplo: chefe");
            output.println("3. Executar exemplo: Harllem");
            output.println("4. Carregar arquivo .qs");
            output.println("0. Sair (ou digite q)");
            output.print("> ");

            String choice = input.nextLine().trim();

            switch (choice.toLowerCase()) {
                case "1" ->
                    runScript("examples/simple_battle.qs",
                            output, errors, false, false);

                case "2" ->
                    runScript("examples/boss_while.qs",
                            output, errors, false, false);

                case "3" ->
                    runScript("examples/harllem_boss.qs",
                            output, errors, false, false);

                case "4" -> {
                    output.print("Caminho do arquivo .qs: ");

                    if (!input.hasNextLine()) return;

                    String path = input.nextLine().trim();

                    if (path.isEmpty()) {
                        errors.println("O caminho não pode ficar vazio.");
                    } else {
                        runScript(path, output, errors, false, false);
                    }
                }

                case "0", "q" -> {
                    output.println("Até a próxima!");
                    return;
                }

                default ->
                    errors.println(RED +
                            "Opção inválida." + RESET);
            }
        }
    }

    static int runScript(
            String file,
            PrintStream output,
            PrintStream errors,
            boolean showTokens,
            boolean showAst) {

        clearScreen(output);

        final Path path;

        try {
            path = Path.of(file);
        } catch (InvalidPathException e) {
            errors.println(RED + "Caminho inválido: " + file + RESET);
            return 1;
        }

        output.println();
        output.println("Arquivo: " + path);

        try {
            String source = Files.readString(path);

            output.println();
            output.println("[1/3] Léxico + Sintático");

            if (showTokens) {
                output.println("--- TOKENS ---");
                Frontend.printTokens(source, output);
            }

            var program = Frontend.parse(source);

            output.println(GREEN + "✔ Análise sintática concluída" + RESET);

            if (showAst) {
                output.println();
                output.println("--- AST ---");
                output.println(AstPrinter.show(program));
            }

            output.println();
            output.println("[2/3] Semântica");

            var semanticErrors =
                    new SemanticAnalyzer().analyze(program);

            if (!semanticErrors.isEmpty()) {
                semanticErrors.forEach(error ->
                        errors.println(RED + path + ": "
                                + error.formatted() + RESET));

                errors.println(RED +
                        semanticErrors.size() +
                        " erro(s) semântico(s)." + RESET);

                return 1;
            }

            output.println(GREEN + "✔ Análise semântica concluída" + RESET);

            output.println();
            output.println("[3/3] Execução");
            output.println("--- BATALHA ---");

            var result = new Interpreter(output).execute(program);

            printResult(result, output);

            return 0;

        } catch (QuestScriptSyntaxException e) {
            printSyntaxError(path, e, errors);
            return 1;

        } catch (CompileError e) {
            errors.println(RED + path + ": "
                    + e.formatted() + RESET);
            return 1;

        } catch (IOException e) {
            errors.println(RED +
                    "Não foi possível ler o arquivo: "
                    + e.getMessage() + RESET);
            return 1;
        }
    }

    private static void clearScreen(PrintStream output) {
        output.print("\033[H\033[2J");
        output.flush();

        // Fallback visual para terminais sem suporte ANSI.
        for (int i = 0; i < 30; i++) {
            output.println();
        }
    }

    private static void printSyntaxError(
            Path path,
            QuestScriptSyntaxException error,
            PrintStream errors) {

        errors.println(RED + "Erro de sintaxe: " +
                error.getMessage() + RESET);

        errors.println("Arquivo: " + path);
        errors.println("Linha: " + error.line()
                + ", coluna: " + error.col());
    }

    private static void printResult(
            Interpreter.ExecutionResult result,
            PrintStream output) {

        output.println();
        output.println("════════ RESULTADO ════════");

        if (result.gameOver()) {
            output.println(RED +
                    "GAME OVER: " + result.playerName()
                    + " chegou a 0 HP." + RESET);

        } else if (result.victory()) {
            output.println(GREEN +
                    "VITÓRIA! Todos os adversários foram derrotados!"
                    + RESET);

        } else {
            output.println("Execução concluída.");
        }

        for (Map.Entry<String, Interpreter.CharacterSnapshot> entry
                : result.characters().entrySet()) {

            var character = entry.getValue();

            String role = character.player()
                    ? " (jogador)" : "";

            int percentage = character.maxHp() == 0
                    ? 0
                    : character.hp() * 100 / character.maxHp();

            int filled = percentage / 10;

            String bar = "█".repeat(filled)
                    + "░".repeat(10 - filled);

            output.printf(
                    "%s%s: [%s] %d/%d HP%n",
                    entry.getKey(),
                    role,
                    bar,
                    character.hp(),
                    character.maxHp()
            );
        }
    }

    private static void printUsage(PrintStream errors) {
        errors.println("uso: Main [arquivo.qs]");
        errors.println("Sem argumentos, abre o menu interativo.");
    }
}

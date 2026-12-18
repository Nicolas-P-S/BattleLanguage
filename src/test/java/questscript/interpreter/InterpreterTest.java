
package questscript.interpreter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import org.junit.jupiter.api.Test;

import questscript.errors.CompileError;
import questscript.parser.Frontend;
import questscript.semantic.SemanticAnalyzer;

class InterpreterTest {

    private record Run(
            Interpreter.ExecutionResult result,
            String output
    ) {}

    private static Run run(String source) {
        var program = Frontend.parse(source);

        var errors = new SemanticAnalyzer().analyze(program);

        assertTrue(
                errors.isEmpty(),
                () -> "erros semânticos inesperados: " + errors
        );

        var output = new ByteArrayOutputStream();

        var result = new Interpreter(
                new PrintStream(output)
        ).execute(program);

        return new Run(result, output.toString());
    }

    @Test
    void variablesAndRoundedDamageDriveCombatUntilEnemyDies() {
        var run = run("""
                character("Player", 20);
                character("Slime", 12);
                player("Player");
                int base = 3;
                float multiplier = 1.5;
                while (health("Slime") > 0) {
                    attack("Player", "Slime", base, multiplier);
                }
                """);

        assertEquals(
                Interpreter.Status.COMPLETED,
                run.result().status()
        );

        assertEquals(
                0,
                run.result().characters().get("Slime").hp()
        );

        assertEquals(
                20,
                run.result().characters().get("Player").hp()
        );

        assertFalse(run.result().gameOver());
    }

    @Test
    void variablesUseNestedScopesAndHealingCannotExceedInitialHp() {
        var run = run("""
                character("Hero", 10);
                character("Enemy", 30);
                player("Hero");
                int turn = 1;
                {
                    int turn = 2;
                    log_battle("scope", turn);
                }
                log_battle("scope", turn);
                turn = turn + 1;
                log_battle("updated", turn);
                attack("Enemy", "Hero", 7, 1.0);
                heal("Hero", 50);
                """);

        assertEquals(
                10,
                run.result().characters().get("Hero").hp()
        );

        assertEquals(
                10,
                run.result().characters().get("Hero").maxHp()
        );

        assertTrue(run.output().contains("[Turn 2] scope"));
        assertTrue(run.output().contains("[Turn 1] scope"));
        assertTrue(run.output().contains("[Turn 2] updated"));

        assertTrue(run.output().contains("Enemy atacou Hero!"));
        assertTrue(run.output().contains("Hero recuperou 7 HP!"));
        assertTrue(run.output().contains("Hero HP: 10/10"));
    }

    @Test
    void playerDeathStopsExecutionAndReturnsGameOver() {
        var run = run("""
                character("Hero", 5);
                character("Boss", 20);
                player("Hero");
                attack("Boss", "Hero", 5, 1.0);
                heal("Hero", 10);
                log_battle("must not print", 1);
                """);

        assertEquals(
                Interpreter.Status.GAME_OVER,
                run.result().status()
        );

        assertEquals(
                0,
                run.result().characters().get("Hero").hp()
        );

        assertTrue(run.output().contains("Boss atacou Hero!"));
        assertTrue(run.output().contains("GAME OVER"));

        assertFalse(run.output().contains("must not print"));
        assertFalse(run.output().contains("recuperou"));
    }

    @Test
    void harllemReceivesDoubleInitialHp() {
        var run = run("""
                character("Hero", 100);
                character("Harllem", 150);
                player("Hero");
                """);

        assertEquals(
                300,
                run.result().characters().get("Harllem").hp()
        );

        assertEquals(
                300,
                run.result().characters().get("Harllem").maxHp()
        );
    }

    @Test
    void victoryOccursWhenAllEnemiesAreDefeated() {
        var run = run("""
                character("Hero", 100);
                character("Enemy", 10);
                player("Hero");
                attack("Hero", "Enemy", 10, 1.0);
                """);

        assertTrue(run.result().victory());
        assertFalse(run.result().gameOver());

        assertEquals(
                0,
                run.result().characters().get("Enemy").hp()
        );
    }

    @Test
    void divisionByVariableZeroIsReportedAtRuntime() {
        var program = Frontend.parse("""
                character("Hero", 10);
                player("Hero");
                int divisor = 0;
                int result = 5 / divisor;
                """);

        assertEquals(
                List.of(),
                new SemanticAnalyzer().analyze(program)
        );

        var error = assertThrows(
                CompileError.class,
                () -> new Interpreter(
                        new PrintStream(new ByteArrayOutputStream())
                ).execute(program)
        );

        assertEquals("Execução", error.phase());

        assertTrue(
                error.getMessage().contains("divisão por zero")
        );
    }

    @Test
    void executionRequiresAPlayerDesignation() {
        var program = Frontend.parse(
                "character(\"Hero\", 10);"
        );

        var error = assertThrows(
                CompileError.class,
                () -> new Interpreter(
                        new PrintStream(new ByteArrayOutputStream())
                ).execute(program)
        );

        assertTrue(
                error.getMessage().contains("player(name)")
        );
    }

    @Test
    void breakStopsWhileAndContinuesAfterIt() {
        var run = run("""
                character("Hero", 10);
                player("Hero");
                int turn = 0;
                while (1) {
                    turn = turn + 1;
                    break;
                    turn = 99;
                }
                log_battle("after", turn);
                """);

        assertEquals(
                "[Turn 1] after" + System.lineSeparator(),
                run.output()
        );
    }

    @Test
    void infiniteWhileIsStoppedByIterationLimit() {
        var program = Frontend.parse("""
                character("Hero", 10);
                player("Hero");
                while (1) {
                    log_battle("loop", 1);
                }
                """);

        var error = assertThrows(
                CompileError.class,
                () -> new Interpreter(
                        new PrintStream(new ByteArrayOutputStream()),
                        3
                ).execute(program)
        );

        assertTrue(
                error.getMessage().contains("limite de 3 iterações")
        );
    }
}

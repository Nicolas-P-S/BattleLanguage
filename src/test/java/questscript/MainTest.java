
package questscript;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

class MainTest {

    @Test
    void interactiveMenuRunsExampleAndReturnsToMenu() {
        var output = new ByteArrayOutputStream();
        var errors = new ByteArrayOutputStream();

        Main.runInteractive(
                new Scanner(new StringReader("1\n0\n")),
                new PrintStream(
                        output,
                        true,
                        StandardCharsets.UTF_8
                ),
                new PrintStream(
                        errors,
                        true,
                        StandardCharsets.UTF_8
                )
        );

        String screen = output.toString(StandardCharsets.UTF_8);

        assertTrue(
                screen.contains("1. Executar exemplo: combate simples")
        );

        assertTrue(
                screen.contains("[Turn 1] The Warrior attacks the Mage!")
        );

        assertTrue(screen.contains("Mage: ["));
        assertTrue(screen.contains("77/80 HP"));

        assertTrue(screen.contains("Até a próxima!"));

        assertEquals(
                "",
                errors.toString(StandardCharsets.UTF_8)
        );
    }

    @Test
    void invalidMenuChoiceIsReportedWithoutLeavingMenu() {
        var output = new ByteArrayOutputStream();
        var errors = new ByteArrayOutputStream();

        Main.runInteractive(
                new Scanner(new StringReader("x\n0\n")),
                new PrintStream(
                        output,
                        true,
                        StandardCharsets.UTF_8
                ),
                new PrintStream(
                        errors,
                        true,
                        StandardCharsets.UTF_8
                )
        );

        assertTrue(
                errors.toString(StandardCharsets.UTF_8)
                        .contains("Opção inválida")
        );

        assertTrue(
                output.toString(StandardCharsets.UTF_8)
                        .contains("Até a próxima!")
        );
    }

    @Test
    void menuLoadsCustomQuestScriptFile() throws IOException {
        Path script = Files.createTempFile(
                "questscript-",
                ".qs"
        );

        try {
            Files.writeString(script, """
                    character("Hero", 25);
                    player("Hero");
                    log_battle("Ready", 1);
                    """);

            var output = new ByteArrayOutputStream();
            var errors = new ByteArrayOutputStream();

            // A opção 4 corresponde a carregar arquivo .qs.
            String input = "4\n" + script + "\n0\n";

            Main.runInteractive(
                    new Scanner(new StringReader(input)),
                    new PrintStream(
                            output,
                            true,
                            StandardCharsets.UTF_8
                    ),
                    new PrintStream(
                            errors,
                            true,
                            StandardCharsets.UTF_8
                    )
            );

            String screen = output.toString(StandardCharsets.UTF_8);

            assertTrue(screen.contains("[Turn 1] Ready"));

            assertTrue(screen.contains("Hero (jogador): ["));

            assertTrue(screen.contains("25/25 HP"));

            assertEquals(
                    "",
                    errors.toString(StandardCharsets.UTF_8)
            );

        } finally {
            Files.deleteIfExists(script);
        }
    }
}

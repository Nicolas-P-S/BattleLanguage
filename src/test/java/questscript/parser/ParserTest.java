
package questscript.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import questscript.ast.Ast;
import questscript.ast.AstPrinter;

import static org.junit.jupiter.api.Assertions.*;

class ParserTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "int hp = 100;",
        "float crit = 1.5;",
        "string nome = \"Guerreiro\";",
        "character(\"Dragon\", 150);",
        "player(\"Dragon\");",
        "attack(\"A\", \"B\", 15, 1.5);",
        "heal(\"Mage\", 20);",
        "log_battle(\"Hit!\", 1);",
        "while (health(\"Dragon\") > 0) { turn = turn + 1; }",
        "while (1) { break; }",
        "if (hp < 40) heal(\"Mage\", 30); else hp = 0;",
        "int x = -(3 + 4) * 2;",
        "int a = 1; // comentário sem quebra de linha no fim",
        ""
    })
    void programasValidos(String src) {
        assertDoesNotThrow(() -> Frontend.parse(src));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "int hp = 100",
        "int hp = ;",
        "while (hp > 0 { }",
        "attack(\"A\", \"B\", 15);",
        "personagem(\"A\", 10);",
        "atacar(\"A\", \"B\", 1, 1.5);",
        "curar(\"A\", 1);",
        "log_batalha(\"evento\", 1);",
        "int = 5;",
        "string s = \"sem fechar;",
        "if hp > 0 { }",
        "{ int a = 1;",
        "int while = 3;",
        "int x = 99999999999;"
    })
    void programasInvalidos(String src) {
        assertThrows(
                QuestScriptSyntaxException.class,
                () -> Frontend.parse(src)
        );
    }

    @ParameterizedTest
    @CsvSource(delimiterString = " => ", value = {
        "1 + 2 * 3         => (+ 1 (* 2 3))",
        "10 - 4 - 3        => (- (- 10 4) 3)",
        "(1 + 2) * 3       => (* (+ 1 2) 3)",
        "-a * b            => (* (- a) b)",
        "5 - -3            => (- 5 (- 3))",
        "a || b && c       => (|| a (&& b c))",
        "a < b == c < d    => (== (< a b) (< c d))",
        "!a && b           => (&& (! a) b)",
        "15 + turno * 2    => (+ 15 (* turno 2))",
        "1.5 * 2 + 1       => (+ (* 1.5 2) 1)"
    })
    void precedenciaEAssociatividade(
            String expr,
            String esperado) {

        var prog = Frontend.parse("int x = " + expr + ";");

        var init = ((Ast.VarDecl) prog.statements().get(0)).init();

        // Compara somente a expressão inicializada.
        assertEquals(esperado, AstPrinter.show(init));
    }

    @Test
    void elsePertenceAoIfMaisInterno() {
        var outer = (Ast.If) Frontend.parse(
                "if (a) if (b) x = 1; else x = 2;"
        ).statements().get(0);

        assertNull(outer.elseBranch());

        assertNotNull(
                ((Ast.If) outer.thenBranch()).elseBranch()
        );
    }

    @Test
    void posicoesLinhaEColuna() {
        var prog = Frontend.parse(
                "int a = 1;\n  int b = 2;"
        );

        var segunda = (Ast.VarDecl) prog.statements().get(1);

        assertEquals(2, segunda.line());
        assertEquals(3, segunda.col());
    }

    @Test
    void stringComAcentoEEscape() {
        var prog = Frontend.parse(
                "string s = \"Dragão \\\"Rei\\\"\";"
        );

        var lit = (Ast.StringLit)
                ((Ast.VarDecl) prog.statements().get(0)).init();

        assertEquals("Dragão \"Rei\"", lit.value());
    }
}

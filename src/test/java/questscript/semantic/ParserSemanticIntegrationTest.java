package questscript.semantic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import questscript.errors.CompileError;
import questscript.parser.Frontend;

/** Testa o caminho completo: texto QuestScript -> parser -> análise semântica (mesma AST). */
class ParserSemanticIntegrationTest {

    private static List<CompileError> analyze(String source) {
        return new SemanticAnalyzer().analyze(Frontend.parse(source));
    }

    private static List<CompileError> analyzeFile(String path) throws IOException {
        return analyze(Files.readString(Path.of(path)));
    }

    // ------------------------------------------------------------ exemplos do repositório

    @Test
    void simpleBattleExampleHasNoErrors() throws IOException {
        assertEquals(List.of(), analyzeFile("examples/simples_battle.qs"));
    }

    @Test
    void bossWhileExampleHasNoErrors() throws IOException {
        assertEquals(List.of(), analyzeFile("examples/boss_while.qs"));
    }

    @Test
    void typeErrorExampleFailsOnHeal() throws IOException {
        var errors = analyzeFile("examples/type_error.qs");
        assertEquals(1, errors.size(), () -> "veio: " + errors);
        assertEquals(3, errors.get(0).line());
        assertTrue(errors.get(0).getMessage().contains("curar"));
        assertTrue(errors.get(0).getMessage().contains("deve ser int"));
    }

    // ------------------------------------------------------------ erros vindos de texto

    @Test
    void undeclaredVariable() {
        var errors = analyze("x = 1;");
        assertEquals(1, errors.size());
        assertTrue(errors.get(0).getMessage().contains("não declarada"));
    }

    @Test
    void intPlusStringIsError() {
        var errors = analyze("int a = 1 + \"a\";");
        assertEquals(1, errors.size());
        assertTrue(errors.get(0).getMessage().contains("operação inválida"));
    }

    @Test
    void characterUsedBeforeCreation() {
        var errors = analyze("curar(\"Mago\", 10);");
        assertEquals(1, errors.size());
        assertTrue(errors.get(0).getMessage().contains("não foi criado"));
    }

    @Test
    void errorCarriesLineAndColumnFromSource() {
        var errors = analyze("int a = 1;\n  int a = 3;");
        assertEquals(1, errors.size());
        assertEquals(2, errors.get(0).line());
        assertEquals(3, errors.get(0).col());
        assertTrue(errors.get(0).formatted().startsWith("[Semântico] linha 2, coluna 3: "));
    }

    @Test
    void bodyWithoutBracesKeepsDeclarationInsideIf() {
        var errors = analyze("if (1) int x = 1; x = 2;");
        assertEquals(1, errors.size());
        assertTrue(errors.get(0).getMessage().contains("não declarada"));
    }

    @Test
    void elseIfIsAccepted() {
        assertEquals(List.of(), analyze("int a = 1; if (a) { } else if (a) { } else { }"));
    }

    @Test
    void vidaIsTypedAsInt() {
        assertEquals(List.of(), analyze("personagem(\"Dragão\", 150); int h = vida(\"Dragão\");"));
    }

    @Test
    void unknownFunctionIsReportedAsSemanticError() {
        var errors = analyze("int h = mana(\"Mago\");");
        assertEquals(1, errors.size());
        assertTrue(errors.get(0).getMessage().contains("mana"));
    }
}

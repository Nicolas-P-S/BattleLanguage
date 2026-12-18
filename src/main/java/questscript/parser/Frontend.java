package questscript.parser;

import org.antlr.v4.runtime.*;
import questscript.ast.Ast;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Frontend {

    private Frontend() {}

    private static final BaseErrorListener RAISING =
            new BaseErrorListener() {

        @Override
        public void syntaxError(
                Recognizer<?, ?> recognizer,
                Object offending,
                int line,
                int charPos,
                String message,
                RecognitionException exception) {

            throw new QuestScriptSyntaxException(
                    line, charPos + 1, message);
        }
    };

    public static Ast.Program parse(String source) {

        var lexer = new QuestScriptLexer(
                CharStreams.fromString(source));

        lexer.removeErrorListeners();
        lexer.addErrorListener(RAISING);

        var parser = new QuestScriptParser(
                new CommonTokenStream(lexer));

        parser.removeErrorListeners();
        parser.addErrorListener(RAISING);

        return (Ast.Program)
                new AstBuilder().visit(parser.program());
    }

    public static void printTokens(
            String source,
            PrintStream output) {

        var lexer = new QuestScriptLexer(
                CharStreams.fromString(source));

        lexer.removeErrorListeners();
        lexer.addErrorListener(RAISING);

        var tokens = lexer.getAllTokens();

        for (Token token : tokens) {
            String name = lexer.getVocabulary()
                    .getSymbolicName(token.getType());

            if (name == null) {
                name = lexer.getVocabulary()
                        .getLiteralName(token.getType());
            }

            output.printf(
                    "Linha %d, coluna %d: %-18s %s%n",
                    token.getLine(),
                    token.getCharPositionInLine() + 1,
                    name,
                    token.getText()
            );
        }

        output.println("EOF");
    }

    public static Ast.Program parseFile(Path path)
            throws IOException {

        return parse(Files.readString(
                path, StandardCharsets.UTF_8));
    }
}

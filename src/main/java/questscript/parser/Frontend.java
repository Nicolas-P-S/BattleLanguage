package questscript.parser;

import org.antlr.v4.runtime.*;
import questscript.ast.Ast;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Frontend {
    private Frontend() {}

    private static final BaseErrorListener RAISING = new BaseErrorListener() {
        @Override
        public void syntaxError(Recognizer<?, ?> r, Object offending, int line,
                                int charPos, String msg, RecognitionException e) {
            throw new QuestScriptSyntaxException(line, charPos + 1, msg);
        }
    };

    public static Ast.Program parse(String source) {
        var lexer = new QuestScriptLexer(CharStreams.fromString(source));
        lexer.removeErrorListeners();
        lexer.addErrorListener(RAISING);

        var parser = new QuestScriptParser(new CommonTokenStream(lexer));
        parser.removeErrorListeners();
        parser.addErrorListener(RAISING);

        return (Ast.Program) new AstBuilder().visit(parser.program());
    }

    public static Ast.Program parseFile(Path path) throws IOException {
        return parse(Files.readString(path, StandardCharsets.UTF_8));
    }
}
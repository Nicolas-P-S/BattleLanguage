package questscript.parser;

public class QuestScriptSyntaxException extends RuntimeException {
    private final int line, col;
    public QuestScriptSyntaxException(int line, int col, String msg) {
        super(msg);
        this.line = line;
        this.col = col;
    }
    public int line() { return line; }
    public int col()  { return col; }
}
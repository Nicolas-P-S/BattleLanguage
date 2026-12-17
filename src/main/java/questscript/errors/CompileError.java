package questscript.errors;

/** Erro de qualquer fase do compilador (léxico, sintático, semântico, execução), sempre com linha e coluna. */
public class CompileError extends RuntimeException {

    private final String phase;
    private final int line;
    private final int col;

    public CompileError(String phase, int line, int col, String message) {
        super(message);
        this.phase = phase;
        this.line = line;
        this.col = col;
    }

    public String phase() { return phase; }
    public int line()     { return line; }
    public int col()      { return col; }

    /** Ex: "[Semântico] linha 8, coluna 1: curar: argumento 2 (quantidade) deve ser int, mas recebeu string" */
    public String formatted() {
        return "[" + phase + "] linha " + line + ", coluna " + col + ": " + getMessage();
    }

    @Override
    public String toString() {
        return formatted();
    }
}

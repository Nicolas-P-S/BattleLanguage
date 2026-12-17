package erros;

/** Erro de qualquer fase do compilador (Léxico, Sintático, Semântico, Execução), sempre com a linha. */
public class ErroCompilacao extends RuntimeException {

    private final String fase;
    private final int linha;

    public ErroCompilacao(String fase, int linha, String mensagem) {
        super(mensagem);
        this.fase = fase;
        this.linha = linha;
    }

    public String fase() {
        return fase;
    }

    public int linha() {
        return linha;
    }

    /** Ex: "[Semântico] linha 8: curar: argumento 2 (quantidade) deve ser int, mas recebeu string" */
    public String formatada() {
        return "[" + fase + "] linha " + linha + ": " + getMessage();
    }

    @Override
    public String toString() {
        return formatada();
    }
}

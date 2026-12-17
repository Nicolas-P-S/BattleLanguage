package ast;

/** Tipos primitivos*/
public enum Tipo {
    INT("int"),
    FLOAT("float"),
    STRING("string"),
    /**
     * Uso interno da análise semântica: tipo de uma expressão que já gerou erro.
     */
    ERRO("<erro>");

    private final String palavra;

    Tipo(String palavra) {
        this.palavra = palavra;
    }

    public boolean numerico() {
        return this == INT || this == FLOAT;
    }

    /** Converte a palavra-chave do código-fonte ("int", "float", "string") no tipo. */
    public static Tipo daPalavra(String palavra) {
        for (Tipo t : values()) {
            if (t != ERRO && t.palavra.equals(palavra)) return t;
        }
        throw new IllegalArgumentException("tipo desconhecido: " + palavra);
    }

    @Override
    public String toString() {
        return palavra;
    }
}

package questscript.ast;

/** Tipos primitivos da QuestScript. */
public enum Type {
    INT("int"),
    FLOAT("float"),
    STRING("string"),
    /**
     * Uso interno da análise semântica: tipo de uma expressão que já gerou erro
     * (evita erros em cascata). Nunca aparece na AST produzida pelo parser.
     */
    ERROR("<erro>");

    private final String keyword;

    Type(String keyword) {
        this.keyword = keyword;
    }

    public boolean isNumeric() {
        return this == INT || this == FLOAT;
    }

    /** Converte a palavra-chave do código-fonte ("int", "float", "string") no tipo. */
    public static Type fromKeyword(String keyword) {
        for (Type t : values()) {
            if (t != ERROR && t.keyword.equals(keyword)) return t;
        }
        throw new IllegalArgumentException("tipo desconhecido: " + keyword);
    }

    @Override
    public String toString() {
        return keyword;
    }
}

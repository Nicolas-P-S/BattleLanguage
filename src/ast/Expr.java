package ast;

/**
 * Expressões da QuestScript. Todo nó guarda a linha do código-fonte para as mensagens de erro.
 *
 * Operadores usados em {@link Binaria}: + - * / % < <= > >= == != && ||
 * Operadores usados em {@link Unaria}: - !
 */
public sealed interface Expr {

    int linha();

    record LitInt(int valor, int linha) implements Expr {}

    record LitFloat(double valor, int linha) implements Expr {}

    record LitString(String valor, int linha) implements Expr {}

    record Var(String nome, int linha) implements Expr {}

    record Unaria(String op, Expr operando, int linha) implements Expr {}

    record Binaria(String op, Expr esq, Expr dir, int linha) implements Expr {}

    /** vida("Dragao") -> HP atual do personagem (int). */
    record Vida(Expr personagem, int linha) implements Expr {}
}

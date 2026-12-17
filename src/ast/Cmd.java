package ast;

import java.util.List;

/** Comandos (instruções) da QuestScript. */
public sealed interface Cmd {

    int linha();

    /** int hp = 100;  — valor pode ser null (ex: "int hp;"). */
    record Declaracao(Tipo tipo, String nome, Expr valor, int linha) implements Cmd {}

    /** hp = hp - 10; */
    record Atribuicao(String nome, Expr valor, int linha) implements Cmd {}

    /** abre um novo escopo. */
    record Bloco(List<Cmd> comandos, int linha) implements Cmd {}

  
    record Se(Expr condicao, Bloco entao, Cmd senao, int linha) implements Cmd {}


    record Enquanto(Expr condicao, Bloco corpo, int linha) implements Cmd {}

    // ---------------------------------------------------------------- comandos do domínio

    /** Comandos nativos de batalha. */
    sealed interface ComandoBatalha extends Cmd {
        /** Nome do comando como escrito no código-fonte. */
        String nomeComando();

        /** Argumentos na ordem em que aparecem na chamada. */
        List<Expr> argumentos();
    }

    /** personagem(nome, hp) — registra um personagem na tabela de personagens. */
    record CriarPersonagem(Expr nome, Expr hp, int linha) implements ComandoBatalha {
        public String nomeComando() { return "personagem"; }
        public List<Expr> argumentos() { return List.of(nome, hp); }
    }

    /** atacar(atacante, alvo, dano_base, multiplicador) — dano = dano_base * multiplicador. */
    record Atacar(Expr atacante, Expr alvo, Expr danoBase, Expr multiplicador, int linha) implements ComandoBatalha {
        public String nomeComando() { return "atacar"; }
        public List<Expr> argumentos() { return List.of(atacante, alvo, danoBase, multiplicador); }
    }

    /** curar(alvo, quantidade) — restaura HP. */
    record Curar(Expr alvo, Expr quantidade, int linha) implements ComandoBatalha {
        public String nomeComando() { return "curar"; }
        public List<Expr> argumentos() { return List.of(alvo, quantidade); }
    }

    /** log_batalha(narracao, turno) — imprime o evento do turno. */
    record LogBatalha(Expr narracao, Expr turno, int linha) implements ComandoBatalha {
        public String nomeComando() { return "log_batalha"; }
        public List<Expr> argumentos() { return List.of(narracao, turno); }
    }
}

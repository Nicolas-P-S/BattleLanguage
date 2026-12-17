package semantic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ast.Cmd;
import ast.Cmd.Atacar;
import ast.Cmd.Atribuicao;
import ast.Cmd.Bloco;
import ast.Cmd.CriarPersonagem;
import ast.Cmd.Curar;
import ast.Cmd.Declaracao;
import ast.Cmd.Enquanto;
import ast.Cmd.LogBatalha;
import ast.Cmd.Se;
import ast.Expr;
import ast.Expr.Binaria;
import ast.Expr.LitFloat;
import ast.Expr.LitInt;
import ast.Expr.LitString;
import ast.Expr.Unaria;
import ast.Expr.Var;
import ast.Expr.Vida;
import ast.Programa;
import ast.Tipo;
import erros.ErroCompilacao;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Testes da análise semântica. As ASTs são montadas à mão (linha = 1 quando não importa),
 * equivalendo ao que o parser produziria para o código mostrado em cada comentário.
 */
class AnalisadorSemanticoTest {

    // ------------------------------------------------------------ helpers para montar a AST

    private static Expr i(int v) { return new LitInt(v, 1); }
    private static Expr f(double v) { return new LitFloat(v, 1); }
    private static Expr s(String v) { return new LitString(v, 1); }
    private static Expr v(String nome) { return new Var(nome, 1); }
    private static Expr v(String nome, int linha) { return new Var(nome, linha); }
    private static Expr op(Expr a, String op, Expr b) { return new Binaria(op, a, b, 1); }
    private static Expr op(Expr a, String op, Expr b, int linha) { return new Binaria(op, a, b, linha); }

    private static Cmd decl(Tipo t, String nome, Expr valor) { return new Declaracao(t, nome, valor, 1); }
    private static Cmd decl(Tipo t, String nome, Expr valor, int linha) { return new Declaracao(t, nome, valor, linha); }
    private static Cmd atrib(String nome, Expr valor) { return new Atribuicao(nome, valor, 1); }
    private static Bloco bloco(Cmd... cmds) { return new Bloco(List.of(cmds), 1); }
    private static Cmd personagem(String nome, int hp) { return new CriarPersonagem(s(nome), i(hp), 1); }

    private static List<ErroCompilacao> analisar(Cmd... cmds) {
        return new AnalisadorSemantico().analisar(new Programa(List.of(cmds)));
    }

    private static void assertSemErros(List<ErroCompilacao> erros) {
        assertTrue(erros.isEmpty(), () -> "esperava nenhum erro, veio: " + erros);
    }

    private static void assertUmErro(List<ErroCompilacao> erros, int linha, String... trechos) {
        assertEquals(1, erros.size(), () -> "esperava 1 erro, veio: " + erros);
        ErroCompilacao e = erros.get(0);
        assertEquals("Semântico", e.fase());
        assertEquals(linha, e.linha(), () -> "linha errada em: " + e);
        for (String t : trechos) {
            assertTrue(e.getMessage().contains(t), () -> "mensagem \"" + e.getMessage() + "\" não contém \"" + t + "\"");
        }
    }

    // ------------------------------------------------------------ programa válido completo

    @Test
    void encontroCompletoValido() {
        /*
         * personagem("Guerreiro", 120);
         * personagem("Dragao", 300);
         * string heroi = "Guerreiro";
         * int dano = 15;
         * float crit = 1.5;
         * int turno = 1;
         * while (vida("Dragao") > 0 && vida("Guerreiro") > 0) {
         *     if (turno % 3 == 0) { atacar(heroi, "Dragao", dano, crit * 2); }
         *     else { atacar(heroi, "Dragao", dano, 1); }      // int promovido a float
         *     if (vida("Guerreiro") < 50) { curar("Guerreiro", 30); }
         *     log_batalha(heroi + " ataca!", turno);
         *     turno = turno + 1;
         * }
         */
        var erros = analisar(
                personagem("Guerreiro", 120),
                personagem("Dragao", 300),
                decl(Tipo.STRING, "heroi", s("Guerreiro")),
                decl(Tipo.INT, "dano", i(15)),
                decl(Tipo.FLOAT, "crit", f(1.5)),
                decl(Tipo.INT, "turno", i(1)),
                new Enquanto(
                        op(op(new Vida(s("Dragao"), 1), ">", i(0)), "&&", op(new Vida(s("Guerreiro"), 1), ">", i(0))),
                        bloco(
                                new Se(op(op(v("turno"), "%", i(3)), "==", i(0)),
                                        bloco(new Atacar(v("heroi"), s("Dragao"), v("dano"), op(v("crit"), "*", i(2)), 1)),
                                        bloco(new Atacar(v("heroi"), s("Dragao"), v("dano"), i(1), 1)), 1),
                                new Se(op(new Vida(s("Guerreiro"), 1), "<", i(50)),
                                        bloco(new Curar(s("Guerreiro"), i(30), 1)), null, 1),
                                new LogBatalha(op(v("heroi"), "+", s(" ataca!")), v("turno"), 1),
                                atrib("turno", op(v("turno"), "+", i(1)))),
                        1));
        assertSemErros(erros);
    }

    // ------------------------------------------------------------ escopo / tabela de símbolos

    @Test
    void variavelNaoDeclarada() {
        // linha 3: mana = 5;
        var erros = analisar(new Atribuicao("mana", i(5), 3));
        assertUmErro(erros, 3, "'mana'", "não declarada");
    }

    @Test
    void usoDeVariavelNaoDeclaradaEmExpressao() {
        // linha 2: int dano = forca * 2;
        var erros = analisar(decl(Tipo.INT, "dano", op(v("forca", 2), "*", i(2)), 2));
        assertUmErro(erros, 2, "'forca'", "não declarada");
    }

    @Test
    void redeclaracaoNoMesmoEscopo() {
        // linha 1: int hp = 100;   linha 4: int hp = 50;
        var erros = analisar(decl(Tipo.INT, "hp", i(100), 1), decl(Tipo.INT, "hp", i(50), 4));
        assertUmErro(erros, 4, "'hp'", "já foi declarada", "linha 1");
    }

    @Test
    void variavelDeBlocoNaoExisteForaDele() {
        // if (1) { int bonus = 10; }   bonus = 20;
        var erros = analisar(
                new Se(i(1), bloco(decl(Tipo.INT, "bonus", i(10))), null, 1),
                new Atribuicao("bonus", i(20), 5));
        assertUmErro(erros, 5, "'bonus'", "não declarada");
    }

    @Test
    void blocoInternoEnxergaVariavelExternaEPodeSombrear() {
        // int hp = 100;  { hp = 90; string hp = "sombra"; }
        var erros = analisar(
                decl(Tipo.INT, "hp", i(100)),
                bloco(atrib("hp", i(90)), decl(Tipo.STRING, "hp", s("sombra"))));
        assertSemErros(erros);
    }

    @Test
    void inicializacaoNaoPodeUsarAPropriaVariavel() {
        // int x = x + 1;
        var erros = analisar(decl(Tipo.INT, "x", op(v("x"), "+", i(1))));
        assertUmErro(erros, 1, "'x'", "não declarada");
    }

    // ------------------------------------------------------------ checagem de tipos

    @Test
    void stringMaisIntEhErro() {
        // linha 7: string msg = "Dano: " + 10;
        var erros = analisar(decl(Tipo.STRING, "msg", op(s("Dano: "), "+", i(10), 7), 7));
        assertUmErro(erros, 7, "string + int", "concatenar");
    }

    @Test
    void stringMaisStringEhConcatenacao() {
        var erros = analisar(decl(Tipo.STRING, "nome", op(s("Bola de "), "+", s("Fogo"))));
        assertSemErros(erros);
    }

    @Test
    void intComFloatViraFloat() {
        // float dano = 15 * 1.5;   (ok)      int dano2 = 15 * 1.5;   (erro)
        var erros = analisar(
                decl(Tipo.FLOAT, "dano", op(i(15), "*", f(1.5))),
                decl(Tipo.INT, "dano2", op(i(15), "*", f(1.5)), 2));
        assertUmErro(erros, 2, "'dano2'", "float", "parte decimal");
    }

    @Test
    void floatAceitaInt() {
        var erros = analisar(decl(Tipo.FLOAT, "crit", i(2)));
        assertSemErros(erros);
    }

    @Test
    void atribuicaoComTipoErrado() {
        // int hp = 100;   linha 2: hp = "cheio";
        var erros = analisar(decl(Tipo.INT, "hp", i(100)), new Atribuicao("hp", s("cheio"), 2));
        assertUmErro(erros, 2, "string", "'hp'", "int");
    }

    @Test
    void moduloSoComInteiros() {
        var erros = analisar(decl(Tipo.FLOAT, "r", op(f(5.0), "%", i(2), 3), 3));
        assertUmErro(erros, 3, "float % int");
    }

    @Test
    void negativoDeStringEhErro() {
        var erros = analisar(decl(Tipo.STRING, "s", new Unaria("-", s("x"), 4), 4));
        assertUmErro(erros, 4, "'-'", "string");
    }

    @Test
    void condicaoDoWhileDeveSerInt() {
        // while ("sim") { }
        var erros = analisar(new Enquanto(new LitString("sim", 6), bloco(), 6));
        assertUmErro(erros, 6, "while", "int", "string");
    }

    @Test
    void condicaoDoIfDeveSerInt() {
        var erros = analisar(new Se(new LitFloat(1.0, 2), bloco(), null, 2));
        assertUmErro(erros, 2, "if", "float");
    }

    @Test
    void comparacaoEntreStringEIntEhErro() {
        var erros = analisar(new Se(op(s("a"), "==", i(1), 3), bloco(), null, 3));
        assertUmErro(erros, 3, "string == int");
    }

    @Test
    void divisaoPorZeroLiteral() {
        var erros = analisar(decl(Tipo.INT, "x", op(i(10), "/", i(0), 2), 2));
        assertUmErro(erros, 2, "divisão por zero");
    }

    @Test
    void erroNaoGeraCascata() {
        // int a = (naoExiste + 1) * 2 + "x";  -> só reporta a variável não declarada
        var erros = analisar(decl(Tipo.INT, "a", op(op(op(v("naoExiste"), "+", i(1)), "*", i(2)), "+", s("x"))));
        assertUmErro(erros, 1, "'naoExiste'");
    }

    @Test
    void reportaTodosOsErrosEmOrdem() {
        var erros = analisar(
                new Atribuicao("a", i(1), 2),
                decl(Tipo.INT, "b", s("x"), 5),
                new Atribuicao("c", i(1), 9));
        assertEquals(List.of(2, 5, 9), erros.stream().map(ErroCompilacao::linha).toList());
    }

    // ------------------------------------------------------------ comandos de batalha

    @Test
    void curarComQuantidadeStringEhErro() {
        // personagem("Mago", 80);   linha 8: curar("Mago", "muito");
        var erros = analisar(personagem("Mago", 80), new Curar(s("Mago"), s("muito"), 8));
        assertUmErro(erros, 8, "curar", "argumento 2", "quantidade", "deve ser int", "recebeu string");
    }

    @Test
    void atacarComArgumentosDeTiposErrados() {
        // atacar("Guerreiro", "Dragao", 1.5, "forte");   -> dano_base e multiplicador errados
        var erros = analisar(
                personagem("Guerreiro", 100), personagem("Dragao", 300),
                new Atacar(s("Guerreiro"), s("Dragao"), f(1.5), s("forte"), 4));
        assertEquals(2, erros.size(), () -> erros.toString());
        assertTrue(erros.get(0).getMessage().contains("dano_base"));
        assertTrue(erros.get(1).getMessage().contains("multiplicador"));
    }

    @Test
    void atacarAceitaMultiplicadorInt() {
        var erros = analisar(personagem("A", 10), personagem("B", 10), new Atacar(s("A"), s("B"), i(5), i(2), 1));
        assertSemErros(erros);
    }

    @Test
    void personagemDeveSerCriadoAntesDeUsar() {
        // linha 2: atacar("Heroi", "Fantasma", 10, 1.0);   (Fantasma nunca foi criado)
        var erros = analisar(personagem("Heroi", 100), new Atacar(s("Heroi"), s("Fantasma"), i(10), f(1.0), 2));
        assertUmErro(erros, 2, "\"Fantasma\"", "não foi criado");
    }

    @Test
    void vidaDePersonagemNaoCriado() {
        var erros = analisar(new Enquanto(op(new Vida(s("Chefe"), 3), ">", i(0)), bloco(), 3));
        assertUmErro(erros, 3, "vida", "\"Chefe\"");
    }

    @Test
    void personagemNaoPodeAtacarASiMesmo() {
        var erros = analisar(personagem("Goblin", 30), new Atacar(s("Goblin"), s("Goblin"), i(5), f(1.0), 2));
        assertUmErro(erros, 2, "a si mesmo");
    }

    @Test
    void danoECuraNegativosLiteraisSaoErro() {
        var erros = analisar(
                personagem("A", 10), personagem("B", 10),
                new Atacar(s("A"), s("B"), new Unaria("-", i(5), 1), f(1.0), 3),
                new Curar(s("A"), new Unaria("-", i(5), 1), 4));
        assertEquals(List.of(3, 4), erros.stream().map(ErroCompilacao::linha).toList());
    }

    @Test
    void personagemComHpZeroEhErro() {
        var erros = analisar(new CriarPersonagem(s("Fantasma"), i(0), 1));
        assertUmErro(erros, 1, "hp inicial");
    }

    @Test
    void nomeDePersonagemViaVariavelEhAceito() {
        // string alvo = "Orc";  personagem(alvo, 50);  curar(alvo, 10);   (conferido só em execução)
        var erros = analisar(
                decl(Tipo.STRING, "alvo", s("Orc")),
                new CriarPersonagem(v("alvo"), i(50), 1),
                new Curar(v("alvo"), i(10), 1));
        assertSemErros(erros);
    }

    @Test
    void logBatalhaComTurnoString() {
        var erros = analisar(new LogBatalha(s("Início"), s("um"), 2));
        assertUmErro(erros, 2, "log_batalha", "turno", "int");
    }
}

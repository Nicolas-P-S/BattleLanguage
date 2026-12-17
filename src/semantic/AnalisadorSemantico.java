package semantic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import ast.Cmd;
import ast.Cmd.Atacar;
import ast.Cmd.Atribuicao;
import ast.Cmd.Bloco;
import ast.Cmd.ComandoBatalha;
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
import static ast.Tipo.ERRO;
import static ast.Tipo.FLOAT;
import static ast.Tipo.INT;
import static ast.Tipo.STRING;
import erros.ErroCompilacao;

/**
 * Análise semântica da QuestScript.
 *
 * Percorre a AST verificando:
 * 
 *   Escopo: variáveis não declaradas, redeclaração no mesmo escopo, visibilidade por bloco;
 *   Tipos: expressões, atribuições e condições de if/while 
 *   Comandos de batalha: quantidade e tipo dos argumentos de cada comando nativo;
 *   Regras do domínio: personagem usado sem ter sido criado, dano/cura negativos,
 *       ataque contra si mesmo, divisão por zero literal.
 * 
 *
 * A análise não para no primeiro erro: todos são coletados e devolvidos em ordem.
 */
public class AnalisadorSemantico {

    public static final String FASE = "Semântico";

    /** Parâmetro de um comando nativo: nome (para as mensagens) e tipo exigido. */
    private record Parametro(String nome, Tipo tipo) {}

    /** Assinaturas dos comandos de batalha. Um int é aceito onde se espera float (promoção). */
    private static final Map<String, List<Parametro>> ASSINATURAS = Map.of(
            "personagem", List.of(new Parametro("nome", STRING), new Parametro("hp", INT)),
            "atacar", List.of(new Parametro("atacante", STRING), new Parametro("alvo", STRING),
                    new Parametro("dano_base", INT), new Parametro("multiplicador", FLOAT)),
            "curar", List.of(new Parametro("alvo", STRING), new Parametro("quantidade", INT)),
            "log_batalha", List.of(new Parametro("narracao", STRING), new Parametro("turno", INT)));

    private TabelaSimbolos tabela;
    private List<ErroCompilacao> erros;
    private Set<String> personagensCriados;

   
    public List<ErroCompilacao> analisar(Programa programa) {
        tabela = new TabelaSimbolos();
        erros = new ArrayList<>();
        personagensCriados = new HashSet<>();
        for (Cmd cmd : programa.comandos()) {
            verificar(cmd);
        }
        return List.copyOf(erros);
    }

    //  comandos

    private void verificar(Cmd cmd) {
        switch (cmd) {
            case Declaracao d -> verificarDeclaracao(d);
            case Atribuicao a -> verificarAtribuicao(a);
            case Bloco b -> {
                tabela.abrirEscopo();
                b.comandos().forEach(this::verificar);
                tabela.fecharEscopo();
            }
            case Se s -> {
                verificarCondicao(s.condicao(), "if");
                verificar(s.entao());
                if (s.senao() != null) verificar(s.senao());
            }
            case Enquanto w -> {
                verificarCondicao(w.condicao(), "while");
                verificar(w.corpo());
            }
            case ComandoBatalha c -> verificarComandoBatalha(c);
        }
    }

    private void verificarDeclaracao(Declaracao d) {
        
        if (d.valor() != null) {
            Tipo tipoValor = tipoDe(d.valor());
            if (!RegrasTipos.atribuivel(d.tipo(), tipoValor)) {
                erro(d.linha(), "não é possível inicializar '%s' (%s) com um valor do tipo %s%s",
                        d.nome(), d.tipo(), tipoValor, dicaConversao(d.tipo(), tipoValor));
            }
        }
        Simbolo existente = tabela.declarar(new Simbolo(d.nome(), d.tipo(), d.linha()));
        if (existente != null) {
            erro(d.linha(), "variável '%s' já foi declarada neste escopo (linha %d)",
                    d.nome(), existente.linhaDeclaracao());
        }
    }

    private void verificarAtribuicao(Atribuicao a) {
        Tipo tipoValor = tipoDe(a.valor());
        Simbolo s = tabela.buscar(a.nome());
        if (s == null) {
            erro(a.linha(), "variável '%s' não declarada", a.nome());
        } else if (!RegrasTipos.atribuivel(s.tipo(), tipoValor)) {
            erro(a.linha(), "não é possível atribuir um valor do tipo %s à variável '%s' (%s)%s",
                    tipoValor, a.nome(), s.tipo(), dicaConversao(s.tipo(), tipoValor));
        }
    }

    private void verificarCondicao(Expr condicao, String comando) {
        Tipo t = tipoDe(condicao);
        if (t != INT && t != ERRO) {
            erro(condicao.linha(), "a condição do %s deve ser int (0 = falso, diferente de 0 = verdadeiro), mas é %s",
                    comando, t);
        }
    }

    //  comandos de batalha

    private void verificarComandoBatalha(ComandoBatalha c) {
        List<Parametro> params = ASSINATURAS.get(c.nomeComando());
        List<Expr> args = c.argumentos();
        if (args.size() != params.size()) { // a gramática já garante, mas a AST pode vir de outro lugar
            erro(c.linha(), "%s espera %d argumentos, mas recebeu %d", c.nomeComando(), params.size(), args.size());
            return;
        }

        for (int i = 0; i < args.size(); i++) {
            Tipo recebido = tipoDe(args.get(i));
            Parametro p = params.get(i);
            if (!RegrasTipos.atribuivel(p.tipo(), recebido)) {
                erro(c.linha(), "%s: argumento %d (%s) deve ser %s, mas recebeu %s",
                        c.nomeComando(), i + 1, p.nome(), p.tipo(), recebido);
            }
        }

        switch (c) {
            case CriarPersonagem p -> {
                stringLiteral(p.nome()).ifPresent(personagensCriados::add);
                constante(p.hp()).filter(hp -> hp <= 0).ifPresent(hp ->
                        erro(c.linha(), "personagem: o hp inicial deve ser maior que zero"));
            }
            case Atacar a -> {
                exigirPersonagemCriado(a.atacante(), c);
                exigirPersonagemCriado(a.alvo(), c);
                Optional<String> atk = stringLiteral(a.atacante());
                if (atk.isPresent() && atk.equals(stringLiteral(a.alvo()))) {
                    erro(c.linha(), "atacar: '%s' não pode atacar a si mesmo", atk.get());
                }
                constante(a.danoBase()).filter(v -> v < 0).ifPresent(v ->
                        erro(c.linha(), "atacar: dano_base não pode ser negativo (use curar para restaurar HP)"));
                constante(a.multiplicador()).filter(v -> v < 0).ifPresent(v ->
                        erro(c.linha(), "atacar: multiplicador não pode ser negativo"));
            }
            case Curar cu -> {
                exigirPersonagemCriado(cu.alvo(), c);
                constante(cu.quantidade()).filter(v -> v < 0).ifPresent(v ->
                        erro(c.linha(), "curar: quantidade não pode ser negativa (use atacar para causar dano)"));
            }
            case LogBatalha l -> {
                constante(l.turno()).filter(v -> v < 0).ifPresent(v ->
                        erro(c.linha(), "log_batalha: o turno não pode ser negativo"));
            }
        }
    }

    /**
     * Se o nome do personagem for um literal, ele precisa ter sido criado antes com personagem(...).
     * Nomes vindos de variáveis só podem ser conferidos em tempo de execução.
     */
    private void exigirPersonagemCriado(Expr nome, ComandoBatalha c) {
        stringLiteral(nome).filter(n -> !personagensCriados.contains(n)).ifPresent(n ->
                erro(c.linha(), "%s: personagem \"%s\" não foi criado (use personagem(\"%s\", hp) antes)",
                        c.nomeComando(), n, n));
    }

    // expressões

    /** Calcula o tipo da expressão, reportando os erros encontrados. */
    private Tipo tipoDe(Expr e) {
        return switch (e) {
            case LitInt l -> INT;
            case LitFloat l -> FLOAT;
            case LitString l -> STRING;
            case Var v -> {
                Simbolo s = tabela.buscar(v.nome());
                if (s == null) {
                    erro(v.linha(), "variável '%s' não declarada", v.nome());
                    yield ERRO;
                }
                yield s.tipo();
            }
            case Unaria u -> {
                Tipo t = tipoDe(u.operando());
                if (t == ERRO) yield ERRO;
                Tipo r = RegrasTipos.unaria(u.op(), t);
                if (r == null) {
                    erro(u.linha(), "operador '%s' não pode ser aplicado a %s", u.op(), t);
                    yield ERRO;
                }
                yield r;
            }
            case Binaria b -> tipoBinaria(b);
            case Vida v -> {
                Tipo t = tipoDe(v.personagem());
                if (t != STRING && t != ERRO) {
                    erro(v.linha(), "vida: argumento 1 (personagem) deve ser string, mas recebeu %s", t);
                }
                stringLiteral(v.personagem()).filter(n -> !personagensCriados.contains(n)).ifPresent(n ->
                        erro(v.linha(), "vida: personagem \"%s\" não foi criado", n));
                yield INT;
            }
        };
    }

    private Tipo tipoBinaria(Binaria b) {
        Tipo esq = tipoDe(b.esq());
        Tipo dir = tipoDe(b.dir());
        if (esq == ERRO || dir == ERRO) return ERRO;

        Tipo r = RegrasTipos.binaria(b.op(), esq, dir);
        if (r == null) {
            String dica = (b.op().equals("+") && (esq == STRING || dir == STRING))
                    ? " (para concatenar, os dois lados devem ser string)" : "";
            erro(b.linha(), "operação inválida: %s %s %s%s", esq, b.op(), dir, dica);
            return ERRO;
        }
        if ((b.op().equals("/") || b.op().equals("%")) && constante(b.dir()).filter(v -> v == 0).isPresent()) {
            erro(b.linha(), "divisão por zero");
        }
        return r;
    }

    // ================================================================ utilitários

    /** Valor de um literal numérico (inclusive negativo, ex: -5), se a expressão for um. */
    private static Optional<Double> constante(Expr e) {
        return switch (e) {
            case LitInt l -> Optional.of((double) l.valor());
            case LitFloat l -> Optional.of(l.valor());
            case Unaria u when u.op().equals("-") -> constante(u.operando()).map(v -> -v);
            default -> Optional.empty();
        };
    }

    private static Optional<String> stringLiteral(Expr e) {
        return e instanceof LitString s ? Optional.of(s.valor()) : Optional.empty();
    }

    private static String dicaConversao(Tipo destino, Tipo origem) {
        return (destino == INT && origem == FLOAT) ? " (float -> int perderia a parte decimal)" : "";
    }

    private void erro(int linha, String formato, Object... args) {
        erros.add(new ErroCompilacao(FASE, linha, String.format(formato, args)));
    }
}

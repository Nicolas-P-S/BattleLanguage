package questscript.semantic;

import static questscript.ast.Type.ERROR;
import static questscript.ast.Type.FLOAT;
import static questscript.ast.Type.INT;
import static questscript.ast.Type.STRING;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import questscript.ast.Ast.*;
import questscript.ast.Type;
import questscript.errors.CompileError;

/**
 * Análise semântica da QuestScript.
 *
 * Percorre a AST (a mesma produzida pelo parser) verificando:
 * - Escopo: variáveis não declaradas, redeclaração no mesmo escopo, visibilidade por bloco;
 * - Tipos: expressões, atribuições e condições de if/while;
 * - Comandos de batalha e função health: quantidade e tipo dos argumentos;
 * - Regras do domínio: personagem usado sem ter sido criado, dano/cura negativos,
 *   ataque contra si mesmo, divisão por zero literal.
 *
 * A análise não para no primeiro erro: todos são coletados e devolvidos em ordem.
 */
public class SemanticAnalyzer {

    public static final String PHASE = "Semântico";

    /** Parâmetro de um comando nativo: nome (para as mensagens) e tipo exigido. */
    private record Parameter(String name, Type type) {}

    /** Assinaturas dos comandos de batalha. Um int é aceito onde se espera float (promoção). */
    private static final Map<String, List<Parameter>> SIGNATURES = Map.of(
            "character", List.of(new Parameter("name", STRING), new Parameter("hp", INT)),
            "player", List.of(new Parameter("name", STRING)),
            "attack", List.of(new Parameter("attacker", STRING), new Parameter("target", STRING),
                    new Parameter("base_damage", INT), new Parameter("multiplier", FLOAT)),
            "heal", List.of(new Parameter("target", STRING), new Parameter("amount", INT)),
            "log_battle", List.of(new Parameter("narration", STRING), new Parameter("turn", INT)));

    private SymbolTable table;
    private List<CompileError> errors;
    private Set<String> createdCharacters;
    private boolean playerDeclared;
    private int loopDepth;

    public List<CompileError> analyze(Program program) {
        table = new SymbolTable();
        errors = new ArrayList<>();
        createdCharacters = new HashSet<>();
        playerDeclared = false;
        loopDepth = 0;
        for (Stmt stmt : program.statements()) {
            check(stmt);
        }
        return List.copyOf(errors);
    }

    // ---------------------------------------------------------------- comandos

    private void check(Stmt stmt) {
        switch (stmt) {
            case VarDecl d -> checkDeclaration(d);
            case Assign a -> checkAssignment(a);
            case Block b -> {
                table.openScope();
                b.statements().forEach(this::check);
                table.closeScope();
            }
            case If i -> {
                checkCondition(i.cond(), "if");
                checkBody(i.thenBranch());
                if (i.elseBranch() != null) checkBody(i.elseBranch());
            }
            case While w -> {
                checkCondition(w.cond(), "while");
                loopDepth++;
                checkBody(w.body());
                loopDepth--;
            }
            case Break b -> {
                if (loopDepth == 0) {
                    error(b, "break só pode ser usado dentro de um while");
                }
            }
            case BattleCommand c -> checkBattleCommand(c);
        }
    }

    /** Corpo de if/while/else: sem chaves, ele ainda ganha um escopo próprio. */
    private void checkBody(Stmt body) {
        if (body instanceof Block) {
            check(body);
        } else {
            table.openScope();
            check(body);
            table.closeScope();
        }
    }

    private void checkDeclaration(VarDecl d) {
        // o inicializador é avaliado ANTES de declarar: "int x = x + 1;" usa um x que não existe
        if (d.init() != null) {
            Type valueType = typeOf(d.init());
            if (!TypeRules.isAssignable(d.varType(), valueType)) {
                error(d, "não é possível inicializar '%s' (%s) com um valor do tipo %s%s",
                        d.name(), d.varType(), valueType, conversionHint(d.varType(), valueType));
            }
        }
        Symbol existing = table.declare(new Symbol(d.name(), d.varType(), d.line()));
        if (existing != null) {
            error(d, "variável '%s' já foi declarada neste escopo (linha %d)",
                    d.name(), existing.declarationLine());
        }
    }

    private void checkAssignment(Assign a) {
        Type valueType = typeOf(a.value());
        Symbol s = table.lookup(a.name());
        if (s == null) {
            error(a, "variável '%s' não declarada", a.name());
        } else if (!TypeRules.isAssignable(s.type(), valueType)) {
            error(a, "não é possível atribuir um valor do tipo %s à variável '%s' (%s)%s",
                    valueType, a.name(), s.type(), conversionHint(s.type(), valueType));
        }
    }

    private void checkCondition(Expr condition, String command) {
        Type t = typeOf(condition);
        if (t != INT && t != ERROR) {
            error(condition, "a condição do %s deve ser int (0 = falso, diferente de 0 = verdadeiro), mas é %s",
                    command, t);
        }
    }

    // ---------------------------------------------------------------- comandos de batalha

    private void checkBattleCommand(BattleCommand c) {
        List<Parameter> params = SIGNATURES.get(c.commandName());
        List<Expr> args = c.arguments();
        if (args.size() != params.size()) { // a gramática já garante, mas a AST pode vir de outro lugar
            error(c, "%s espera %d argumentos, mas recebeu %d", c.commandName(), params.size(), args.size());
            return;
        }

        for (int i = 0; i < args.size(); i++) {
            Type received = typeOf(args.get(i));
            Parameter p = params.get(i);
            if (!TypeRules.isAssignable(p.type(), received)) {
                error(c, "%s: argumento %d (%s) deve ser %s, mas recebeu %s",
                        c.commandName(), i + 1, p.name(), p.type(), received);
            }
        }

        switch (c) {
            case CharacterCall p -> {
                stringLiteral(p.name()).ifPresent(createdCharacters::add);
                constant(p.hp()).filter(hp -> hp <= 0).ifPresent(hp ->
                        error(c, "character: o hp inicial deve ser maior que zero"));
            }
            case PlayerCall p -> {
                requireCreated(p.name(), c);
                if (playerDeclared) {
                    error(c, "player: somente um personagem pode ser marcado como jogador");
                }
                playerDeclared = true;
            }
            case AttackCall a -> {
                requireCreated(a.attacker(), c);
                requireCreated(a.target(), c);
                Optional<String> attacker = stringLiteral(a.attacker());
                if (attacker.isPresent() && attacker.equals(stringLiteral(a.target()))) {
                    error(c, "attack: '%s' não pode atacar a si mesmo", attacker.get());
                }
                constant(a.baseDamage()).filter(v -> v < 0).ifPresent(v ->
                        error(c, "attack: base_damage não pode ser negativo (use heal para restaurar HP)"));
                constant(a.multiplier()).filter(v -> v < 0).ifPresent(v ->
                        error(c, "attack: multiplier não pode ser negativo"));
            }
            case HealCall h -> {
                requireCreated(h.target(), c);
                constant(h.amount()).filter(v -> v < 0).ifPresent(v ->
                        error(c, "heal: amount não pode ser negativa (use attack para causar dano)"));
            }
            case LogCall l -> constant(l.turn()).filter(v -> v < 0).ifPresent(v ->
                    error(c, "log_battle: turn cannot be negative"));
        }
    }

    /**
     * Se o nome do personagem for um literal, ele precisa ter sido criado antes com character(...).
     * Nomes vindos de variáveis só podem ser conferidos em tempo de execução.
     */
    private void requireCreated(Expr name, BattleCommand c) {
        stringLiteral(name).filter(n -> !createdCharacters.contains(n)).ifPresent(n ->
                error(c, "%s: personagem \"%s\" não foi criado (use character(\"%s\", hp) antes)",
                        c.commandName(), n, n));
    }

    // ---------------------------------------------------------------- expressões

    /** Calcula o tipo da expressão, reportando os erros encontrados. */
    private Type typeOf(Expr e) {
        return switch (e) {
            case IntLit l -> INT;
            case FloatLit l -> FLOAT;
            case StringLit l -> STRING;
            case VarRef v -> {
                Symbol s = table.lookup(v.name());
                if (s == null) {
                    error(v, "variável '%s' não declarada", v.name());
                    yield ERROR;
                }
                yield s.type();
            }
            case UnaryOp u -> {
                Type t = typeOf(u.operand());
                if (t == ERROR) yield ERROR;
                Type r = TypeRules.unary(u.op(), t);
                if (r == null) {
                    error(u, "operador '%s' não pode ser aplicado a %s", u.op(), t);
                    yield ERROR;
                }
                yield r;
            }
            case BinaryOp b -> typeOfBinary(b);
            case CallExpr c -> typeOfCall(c);
        };
    }

    private Type typeOfBinary(BinaryOp b) {
        Type left = typeOf(b.left());
        Type right = typeOf(b.right());
        if (left == ERROR || right == ERROR) return ERROR;

        Type r = TypeRules.binary(b.op(), left, right);
        if (r == null) {
            String hint = (b.op().equals("+") && (left == STRING || right == STRING))
                    ? " (para concatenar, os dois lados devem ser string)" : "";
            error(b, "operação inválida: %s %s %s%s", left, b.op(), right, hint);
            return ERROR;
        }
        if ((b.op().equals("/") || b.op().equals("%")) && constant(b.right()).filter(v -> v == 0).isPresent()) {
            error(b, "divisão por zero");
        }
        return r;
    }

    /** A única função nativa é health(character) -> int (HP atual). */
    private Type typeOfCall(CallExpr c) {
        List<Type> argTypes = c.args().stream().map(this::typeOf).toList();

        if (!c.name().equals("health")) {
            error(c, "função '%s' não existe (a única função nativa é health)", c.name());
            return ERROR;
        }
        if (argTypes.size() != 1) {
            error(c, "health espera 1 argumento, mas recebeu %d", argTypes.size());
            return ERROR;
        }
        Type t = argTypes.get(0);
        if (t != STRING && t != ERROR) {
            error(c, "health: argumento 1 (character) deve ser string, mas recebeu %s", t);
        }
        stringLiteral(c.args().get(0)).filter(n -> !createdCharacters.contains(n)).ifPresent(n ->
                error(c, "health: personagem \"%s\" não foi criado", n));
        return INT;
    }

    // ---------------------------------------------------------------- utilitários

    /** Valor de um literal numérico (inclusive negativo, ex: -5), se a expressão for um. */
    private static Optional<Double> constant(Expr e) {
        return switch (e) {
            case IntLit l -> Optional.of((double) l.value());
            case FloatLit l -> Optional.of(l.value());
            case UnaryOp u when u.op().equals("-") -> constant(u.operand()).map(v -> -v);
            default -> Optional.empty();
        };
    }

    private static Optional<String> stringLiteral(Expr e) {
        return e instanceof StringLit s ? Optional.of(s.value()) : Optional.empty();
    }

    private static String conversionHint(Type target, Type source) {
        return (target == INT && source == FLOAT) ? " (float -> int perderia a parte decimal)" : "";
    }

    private void error(Node at, String format, Object... args) {
        errors.add(new CompileError(PHASE, at.line(), at.col(), String.format(format, args)));
    }
}

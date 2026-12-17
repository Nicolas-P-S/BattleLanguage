package questscript.semantic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import questscript.ast.Ast.*;
import questscript.ast.Type;
import questscript.errors.CompileError;

/**
 * Testes da análise semântica. As ASTs são montadas à mão (linha = 1 quando não importa),
 * equivalendo ao que o parser produziria para o código mostrado em cada comentário.
 */
class SemanticAnalyzerTest {

    // ------------------------------------------------------------ helpers para montar a AST

    private static Expr i(int v) { return new IntLit(1, 1, v); }
    private static Expr f(double v) { return new FloatLit(1, 1, v); }
    private static Expr s(String v) { return new StringLit(1, 1, v); }
    private static Expr v(String name) { return v(name, 1); }
    private static Expr v(String name, int line) { return new VarRef(line, 1, name); }
    private static Expr op(Expr a, String op, Expr b) { return op(a, op, b, 1); }
    private static Expr op(Expr a, String op, Expr b, int line) { return new BinaryOp(line, 1, op, a, b); }
    private static Expr neg(Expr e, int line) { return new UnaryOp(line, 1, "-", e); }
    private static Expr vida(Expr who) { return vida(who, 1); }
    private static Expr vida(Expr who, int line) { return new CallExpr(line, 1, "vida", List.of(who)); }

    private static Stmt decl(Type t, String name, Expr value) { return decl(t, name, value, 1); }
    private static Stmt decl(Type t, String name, Expr value, int line) { return new VarDecl(line, 1, t, name, value); }
    private static Stmt assign(String name, Expr value) { return assign(name, value, 1); }
    private static Stmt assign(String name, Expr value, int line) { return new Assign(line, 1, name, value); }
    private static Block block(Stmt... stmts) { return new Block(1, 1, List.of(stmts)); }
    private static Stmt ifStmt(Expr cond, Stmt then, Stmt otherwise, int line) { return new If(line, 1, cond, then, otherwise); }
    private static Stmt whileStmt(Expr cond, Stmt body, int line) { return new While(line, 1, cond, body); }
    private static Stmt character(String name, int hp) { return new PersonagemCall(1, 1, s(name), i(hp)); }
    private static Stmt attack(Expr a, Expr t, Expr dmg, Expr mult, int line) { return new AtacarCall(line, 1, a, t, dmg, mult); }
    private static Stmt heal(Expr target, Expr amount, int line) { return new CurarCall(line, 1, target, amount); }
    private static Stmt log(Expr text, Expr turn, int line) { return new LogCall(line, 1, text, turn); }

    private static List<CompileError> analyze(Stmt... stmts) {
        return new SemanticAnalyzer().analyze(new Program(1, 1, List.of(stmts)));
    }

    private static void assertNoErrors(List<CompileError> errors) {
        assertTrue(errors.isEmpty(), () -> "esperava nenhum erro, veio: " + errors);
    }

    private static void assertOneError(List<CompileError> errors, int line, String... fragments) {
        assertEquals(1, errors.size(), () -> "esperava 1 erro, veio: " + errors);
        CompileError e = errors.get(0);
        assertEquals("Semântico", e.phase());
        assertEquals(line, e.line(), () -> "linha errada em: " + e);
        for (String t : fragments) {
            assertTrue(e.getMessage().contains(t), () -> "mensagem \"" + e.getMessage() + "\" não contém \"" + t + "\"");
        }
    }

    // ------------------------------------------------------------ programa válido completo

    @Test
    void validFullEncounter() {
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
        var errors = analyze(
                character("Guerreiro", 120),
                character("Dragao", 300),
                decl(Type.STRING, "heroi", s("Guerreiro")),
                decl(Type.INT, "dano", i(15)),
                decl(Type.FLOAT, "crit", f(1.5)),
                decl(Type.INT, "turno", i(1)),
                whileStmt(
                        op(op(vida(s("Dragao")), ">", i(0)), "&&", op(vida(s("Guerreiro")), ">", i(0))),
                        block(
                                ifStmt(op(op(v("turno"), "%", i(3)), "==", i(0)),
                                        block(attack(v("heroi"), s("Dragao"), v("dano"), op(v("crit"), "*", i(2)), 1)),
                                        block(attack(v("heroi"), s("Dragao"), v("dano"), i(1), 1)), 1),
                                ifStmt(op(vida(s("Guerreiro")), "<", i(50)),
                                        block(heal(s("Guerreiro"), i(30), 1)), null, 1),
                                log(op(v("heroi"), "+", s(" ataca!")), v("turno"), 1),
                                assign("turno", op(v("turno"), "+", i(1)))),
                        1));
        assertNoErrors(errors);
    }

    // ------------------------------------------------------------ escopo / tabela de símbolos

    @Test
    void undeclaredVariable() {
        // linha 3: mana = 5;
        var errors = analyze(assign("mana", i(5), 3));
        assertOneError(errors, 3, "'mana'", "não declarada");
    }

    @Test
    void undeclaredVariableInExpression() {
        // linha 2: int dano = forca * 2;
        var errors = analyze(decl(Type.INT, "dano", op(v("forca", 2), "*", i(2)), 2));
        assertOneError(errors, 2, "'forca'", "não declarada");
    }

    @Test
    void redeclarationInSameScope() {
        // linha 1: int hp = 100;   linha 4: int hp = 50;
        var errors = analyze(decl(Type.INT, "hp", i(100), 1), decl(Type.INT, "hp", i(50), 4));
        assertOneError(errors, 4, "'hp'", "já foi declarada", "linha 1");
    }

    @Test
    void blockVariableIsNotVisibleOutsideIt() {
        // if (1) { int bonus = 10; }   bonus = 20;
        var errors = analyze(
                ifStmt(i(1), block(decl(Type.INT, "bonus", i(10))), null, 1),
                assign("bonus", i(20), 5));
        assertOneError(errors, 5, "'bonus'", "não declarada");
    }

    @Test
    void innerBlockSeesOuterVariableAndCanShadow() {
        // int hp = 100;  { hp = 90; string hp = "sombra"; }
        var errors = analyze(
                decl(Type.INT, "hp", i(100)),
                block(assign("hp", i(90)), decl(Type.STRING, "hp", s("sombra"))));
        assertNoErrors(errors);
    }

    @Test
    void initializerCannotUseTheVariableBeingDeclared() {
        // int x = x + 1;
        var errors = analyze(decl(Type.INT, "x", op(v("x"), "+", i(1))));
        assertOneError(errors, 1, "'x'", "não declarada");
    }

    @Test
    void bodyWithoutBracesHasItsOwnScope() {
        // if (1) int x = 1;   x = 2;
        var errors = analyze(
                ifStmt(i(1), decl(Type.INT, "x", i(1)), null, 1),
                assign("x", i(2), 2));
        assertOneError(errors, 2, "'x'", "não declarada");
    }

    // ------------------------------------------------------------ checagem de tipos

    @Test
    void stringPlusIntIsError() {
        // linha 7: string msg = "Dano: " + 10;
        var errors = analyze(decl(Type.STRING, "msg", op(s("Dano: "), "+", i(10), 7), 7));
        assertOneError(errors, 7, "string + int", "concatenar");
    }

    @Test
    void stringPlusStringIsConcatenation() {
        var errors = analyze(decl(Type.STRING, "nome", op(s("Bola de "), "+", s("Fogo"))));
        assertNoErrors(errors);
    }

    @Test
    void intTimesFloatIsFloat() {
        // float dano = 15 * 1.5;   (ok)      int dano2 = 15 * 1.5;   (erro)
        var errors = analyze(
                decl(Type.FLOAT, "dano", op(i(15), "*", f(1.5))),
                decl(Type.INT, "dano2", op(i(15), "*", f(1.5)), 2));
        assertOneError(errors, 2, "'dano2'", "float", "parte decimal");
    }

    @Test
    void floatAcceptsInt() {
        var errors = analyze(decl(Type.FLOAT, "crit", i(2)));
        assertNoErrors(errors);
    }

    @Test
    void assignmentWithWrongType() {
        // int hp = 100;   linha 2: hp = "cheio";
        var errors = analyze(decl(Type.INT, "hp", i(100)), assign("hp", s("cheio"), 2));
        assertOneError(errors, 2, "string", "'hp'", "int");
    }

    @Test
    void moduloOnlyOnInts() {
        var errors = analyze(decl(Type.FLOAT, "r", op(f(5.0), "%", i(2), 3), 3));
        assertOneError(errors, 3, "float % int");
    }

    @Test
    void negatingStringIsError() {
        var errors = analyze(decl(Type.STRING, "s", neg(s("x"), 4), 4));
        assertOneError(errors, 4, "'-'", "string");
    }

    @Test
    void whileConditionMustBeInt() {
        // while ("sim") { }
        var errors = analyze(whileStmt(new StringLit(6, 1, "sim"), block(), 6));
        assertOneError(errors, 6, "while", "int", "string");
    }

    @Test
    void ifConditionMustBeInt() {
        var errors = analyze(ifStmt(new FloatLit(2, 1, 1.0), block(), null, 2));
        assertOneError(errors, 2, "if", "float");
    }

    @Test
    void comparingStringWithIntIsError() {
        var errors = analyze(ifStmt(op(s("a"), "==", i(1), 3), block(), null, 3));
        assertOneError(errors, 3, "string == int");
    }

    @Test
    void literalDivisionByZero() {
        var errors = analyze(decl(Type.INT, "x", op(i(10), "/", i(0), 2), 2));
        assertOneError(errors, 2, "divisão por zero");
    }

    @Test
    void errorDoesNotCascade() {
        // int a = (naoExiste + 1) * 2 + "x";  -> só reporta a variável não declarada
        var errors = analyze(decl(Type.INT, "a", op(op(op(v("naoExiste"), "+", i(1)), "*", i(2)), "+", s("x"))));
        assertOneError(errors, 1, "'naoExiste'");
    }

    @Test
    void reportsAllErrorsInOrder() {
        var errors = analyze(
                assign("a", i(1), 2),
                decl(Type.INT, "b", s("x"), 5),
                assign("c", i(1), 9));
        assertEquals(List.of(2, 5, 9), errors.stream().map(CompileError::line).toList());
    }

    // ------------------------------------------------------------ comandos de batalha e vida()

    @Test
    void healWithStringAmountIsError() {
        // personagem("Mago", 80);   linha 8: curar("Mago", "muito");
        var errors = analyze(character("Mago", 80), heal(s("Mago"), s("muito"), 8));
        assertOneError(errors, 8, "curar", "argumento 2", "quantidade", "deve ser int", "recebeu string");
    }

    @Test
    void attackWithWrongArgumentTypes() {
        // atacar("Guerreiro", "Dragao", 1.5, "forte");   -> dano_base e multiplicador errados
        var errors = analyze(
                character("Guerreiro", 100), character("Dragao", 300),
                attack(s("Guerreiro"), s("Dragao"), f(1.5), s("forte"), 4));
        assertEquals(2, errors.size(), () -> errors.toString());
        assertTrue(errors.get(0).getMessage().contains("dano_base"));
        assertTrue(errors.get(1).getMessage().contains("multiplicador"));
    }

    @Test
    void attackAcceptsIntMultiplier() {
        var errors = analyze(character("A", 10), character("B", 10), attack(s("A"), s("B"), i(5), i(2), 1));
        assertNoErrors(errors);
    }

    @Test
    void characterMustBeCreatedBeforeUse() {
        // linha 2: atacar("Heroi", "Fantasma", 10, 1.0);   (Fantasma nunca foi criado)
        var errors = analyze(character("Heroi", 100), attack(s("Heroi"), s("Fantasma"), i(10), f(1.0), 2));
        assertOneError(errors, 2, "\"Fantasma\"", "não foi criado");
    }

    @Test
    void vidaOfUncreatedCharacter() {
        var errors = analyze(whileStmt(op(vida(s("Chefe"), 3), ">", i(0)), block(), 3));
        assertOneError(errors, 3, "vida", "\"Chefe\"");
    }

    @Test
    void vidaNeedsStringArgument() {
        var errors = analyze(decl(Type.INT, "h", vida(i(5), 2), 2));
        assertOneError(errors, 2, "vida", "deve ser string", "recebeu int");
    }

    @Test
    void unknownFunctionIsError() {
        var errors = analyze(decl(Type.INT, "h", new CallExpr(2, 1, "mana", List.of(s("Mago"))), 2));
        assertOneError(errors, 2, "'mana'", "não existe");
    }

    @Test
    void vidaWithWrongNumberOfArguments() {
        var errors = analyze(decl(Type.INT, "h", new CallExpr(2, 1, "vida", List.of()), 2));
        assertOneError(errors, 2, "vida", "1 argumento");
    }

    @Test
    void characterCannotAttackItself() {
        var errors = analyze(character("Goblin", 30), attack(s("Goblin"), s("Goblin"), i(5), f(1.0), 2));
        assertOneError(errors, 2, "a si mesmo");
    }

    @Test
    void negativeLiteralDamageAndHealAreErrors() {
        var errors = analyze(
                character("A", 10), character("B", 10),
                attack(s("A"), s("B"), neg(i(5), 1), f(1.0), 3),
                heal(s("A"), neg(i(5), 1), 4));
        assertEquals(List.of(3, 4), errors.stream().map(CompileError::line).toList());
    }

    @Test
    void zeroHpCharacterIsError() {
        var errors = analyze(new PersonagemCall(1, 1, s("Fantasma"), i(0)));
        assertOneError(errors, 1, "hp inicial");
    }

    @Test
    void characterNameViaVariableIsAccepted() {
        // string alvo = "Orc";  personagem(alvo, 50);  curar(alvo, 10);   (conferido só em execução)
        var errors = analyze(
                decl(Type.STRING, "alvo", s("Orc")),
                new PersonagemCall(1, 1, v("alvo"), i(50)),
                heal(v("alvo"), i(10), 1));
        assertNoErrors(errors);
    }

    @Test
    void logBattleWithStringTurn() {
        var errors = analyze(log(s("Início"), s("um"), 2));
        assertOneError(errors, 2, "log_batalha", "turno", "int");
    }
}

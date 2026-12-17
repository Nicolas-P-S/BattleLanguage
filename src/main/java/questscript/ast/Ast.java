package questscript.ast;

import java.util.List;

public final class Ast {
    private Ast() {}

    public interface Node { int line(); int col(); }
    public sealed interface Stmt extends Node {}
    public sealed interface Expr extends Node {}

    public record Program(int line, int col, List<Stmt> statements) implements Node {}

    // Comandos
    public record VarDecl(int line, int col, Type varType, String name, Expr init) implements Stmt {}
    public record Assign(int line, int col, String name, Expr value) implements Stmt {}
    public record Block(int line, int col, List<Stmt> statements) implements Stmt {}
    public record If(int line, int col, Expr cond, Stmt thenBranch, Stmt elseBranch) implements Stmt {} // else pode ser null
    public record While(int line, int col, Expr cond, Stmt body) implements Stmt {}

    /** Comandos nativos do domínio (personagem, atacar, curar, log_batalha). */
    public sealed interface BattleCommand extends Stmt {
        /** Nome do comando como escrito no código-fonte. */
        String commandName();
        /** Argumentos na ordem em que aparecem na chamada. */
        List<Expr> arguments();
    }

    public record PersonagemCall(int line, int col, Expr name, Expr hp) implements BattleCommand {
        public String commandName() { return "personagem"; }
        public List<Expr> arguments() { return List.of(name, hp); }
    }
    public record AtacarCall(int line, int col, Expr attacker, Expr target, Expr baseDamage, Expr multiplier) implements BattleCommand {
        public String commandName() { return "atacar"; }
        public List<Expr> arguments() { return List.of(attacker, target, baseDamage, multiplier); }
    }
    public record CurarCall(int line, int col, Expr target, Expr amount) implements BattleCommand {
        public String commandName() { return "curar"; }
        public List<Expr> arguments() { return List.of(target, amount); }
    }
    public record LogCall(int line, int col, Expr narration, Expr turn) implements BattleCommand {
        public String commandName() { return "log_batalha"; }
        public List<Expr> arguments() { return List.of(narration, turn); }
    }

    // Expressões
    public record BinaryOp(int line, int col, String op, Expr left, Expr right) implements Expr {}
    public record UnaryOp(int line, int col, String op, Expr operand) implements Expr {}
    public record IntLit(int line, int col, int value) implements Expr {}
    public record FloatLit(int line, int col, double value) implements Expr {}
    public record StringLit(int line, int col, String value) implements Expr {}
    public record VarRef(int line, int col, String name) implements Expr {}
    public record CallExpr(int line, int col, String name, List<Expr> args) implements Expr {}
}

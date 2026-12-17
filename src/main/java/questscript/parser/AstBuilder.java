package questscript.parser;

import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import questscript.ast.Ast.*;
import questscript.ast.Type;

import java.util.List;

public final class AstBuilder extends QuestScriptBaseVisitor<Object> {

    private static int line(ParserRuleContext c) { return c.getStart().getLine(); }
    private static int col(ParserRuleContext c)  { return c.getStart().getCharPositionInLine() + 1; }

    private Expr expr(ParserRuleContext c) { return (Expr) visit(c); }
    private Stmt stmt(ParserRuleContext c) { return (Stmt) visit(c); }
    private List<Expr> exprs(List<? extends ParserRuleContext> l) { return l.stream().map(this::expr).toList(); }

    // ---------- programa e comandos ----------
    @Override public Object visitProgram(QuestScriptParser.ProgramContext c) {
        return new Program(1, 1, c.statement().stream().map(this::stmt).toList());
    }

    @Override public Object visitStatement(QuestScriptParser.StatementContext c) {
        return visit(c.getChild(0));   // sem isso, o visitChildren padrão pode devolver null
    }

    @Override public Object visitBlock(QuestScriptParser.BlockContext c) {
        return new Block(line(c), col(c), c.statement().stream().map(this::stmt).toList());
    }

    @Override public Object visitDeclaration(QuestScriptParser.DeclarationContext c) {
        return new VarDecl(line(c), col(c), Type.fromKeyword(c.type().getText()), c.ID().getText(), expr(c.expr()));
    }

    @Override public Object visitAssignment(QuestScriptParser.AssignmentContext c) {
        return new Assign(line(c), col(c), c.ID().getText(), expr(c.expr()));
    }

    @Override public Object visitBreakStmt(QuestScriptParser.BreakStmtContext c) {
        return new Break(line(c), col(c));
    }

    @Override public Object visitWhileStmt(QuestScriptParser.WhileStmtContext c) {
        return new While(line(c), col(c), expr(c.expr()), stmt(c.statement()));
    }

    @Override public Object visitIfStmt(QuestScriptParser.IfStmtContext c) {
        var s = c.statement();
        return new If(line(c), col(c), expr(c.expr()), stmt(s.get(0)), s.size() > 1 ? stmt(s.get(1)) : null);
    }

    @Override public Object visitCharacterCmd(QuestScriptParser.CharacterCmdContext c) {
        var e = exprs(c.expr());
        return new CharacterCall(line(c), col(c), e.get(0), e.get(1));
    }

    @Override public Object visitPlayerCmd(QuestScriptParser.PlayerCmdContext c) {
        return new PlayerCall(line(c), col(c), expr(c.expr()));
    }

    @Override public Object visitAttackCmd(QuestScriptParser.AttackCmdContext c) {
        var e = exprs(c.expr());
        return new AttackCall(line(c), col(c), e.get(0), e.get(1), e.get(2), e.get(3));
    }

    @Override public Object visitHealCmd(QuestScriptParser.HealCmdContext c) {
        var e = exprs(c.expr());
        return new HealCall(line(c), col(c), e.get(0), e.get(1));
    }

    @Override public Object visitLogBattleCmd(QuestScriptParser.LogBattleCmdContext c) {
        var e = exprs(c.expr());
        return new LogCall(line(c), col(c), e.get(0), e.get(1));
    }

    // ---------- expressões ----------
    private Expr bin(Token op, ParserRuleContext l, ParserRuleContext r) {
        // posição do operador: melhor para erros semânticos ("não dá para somar string com int")
        return new BinaryOp(op.getLine(), op.getCharPositionInLine() + 1, op.getText(), expr(l), expr(r));
    }

    @Override public Object visitMulDivExpr(QuestScriptParser.MulDivExprContext c) { return bin(c.op, c.expr(0), c.expr(1)); }
    @Override public Object visitAddSubExpr(QuestScriptParser.AddSubExprContext c) { return bin(c.op, c.expr(0), c.expr(1)); }
    @Override public Object visitRelExpr(QuestScriptParser.RelExprContext c)       { return bin(c.op, c.expr(0), c.expr(1)); }
    @Override public Object visitEqExpr(QuestScriptParser.EqExprContext c)         { return bin(c.op, c.expr(0), c.expr(1)); }
    @Override public Object visitAndExpr(QuestScriptParser.AndExprContext c)       { return bin(c.op, c.expr(0), c.expr(1)); }
    @Override public Object visitOrExpr(QuestScriptParser.OrExprContext c)         { return bin(c.op, c.expr(0), c.expr(1)); }

    @Override public Object visitNegExpr(QuestScriptParser.NegExprContext c) {
        return new UnaryOp(line(c), col(c), "-", expr(c.expr()));
    }
    @Override public Object visitNotExpr(QuestScriptParser.NotExprContext c) {
        return new UnaryOp(line(c), col(c), "!", expr(c.expr()));
    }
    @Override public Object visitParenExpr(QuestScriptParser.ParenExprContext c) {
        return visit(c.expr());        // parênteses não geram nó
    }

    @Override public Object visitIntLit(QuestScriptParser.IntLitContext c) {
        String t = c.INT().getText();
        try {
            return new IntLit(line(c), col(c), Integer.parseInt(t));
        } catch (NumberFormatException e) {
            throw new QuestScriptSyntaxException(line(c), col(c), "inteiro fora do intervalo: " + t);
        }
    }
    @Override public Object visitFloatLit(QuestScriptParser.FloatLitContext c) {
        return new FloatLit(line(c), col(c), Double.parseDouble(c.FLOAT().getText()));
    }
    @Override public Object visitStringLit(QuestScriptParser.StringLitContext c) {
        return new StringLit(line(c), col(c), unescape(c.STRING().getText()));
    }
    @Override public Object visitVarRef(QuestScriptParser.VarRefContext c) {
        return new VarRef(line(c), col(c), c.ID().getText());
    }
    @Override public Object visitCallExpr(QuestScriptParser.CallExprContext c) {
        return new CallExpr(line(c), col(c), c.ID().getText(), exprs(c.expr()));
    }

    private static String unescape(String raw) {
        String s = raw.substring(1, raw.length() - 1);   // remove as aspas
        var sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                sb.append(switch (n) { case 'n' -> '\n'; case 't' -> '\t'; default -> n; });
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }
}
package questscript.ast;

import java.util.stream.Collectors;

public final class AstPrinter {
    private AstPrinter() {}

    public static String show(Ast.Expr e) {
        return switch (e) {
            case Ast.IntLit n    -> String.valueOf(n.value());
            case Ast.FloatLit f  -> String.valueOf(f.value());
            case Ast.StringLit s -> "\"" + s.value() + "\"";
            case Ast.VarRef v    -> v.name();
            case Ast.UnaryOp u   -> "(" + u.op() + " " + show(u.operand()) + ")";
            case Ast.BinaryOp b  -> "(" + b.op() + " " + show(b.left()) + " " + show(b.right()) + ")";
            case Ast.CallExpr c  -> "(" + c.name()
                    + c.args().stream().map(a -> " " + show(a)).collect(Collectors.joining()) + ")";
        };
    }
}
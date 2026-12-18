
package questscript.ast;

import java.util.stream.Collectors;

public final class AstPrinter {

    private AstPrinter() {}

    // Imprime o programa inteiro.
    public static String show(Ast.Program program) {
        StringBuilder result = new StringBuilder();

        result.append("Program\n");

        for (Ast.Stmt statement : program.statements()) {
            result.append(showStatement(statement, "  "));
        }

        return result.toString();
    }

    // Imprime somente uma expressão.
    // Exemplo: (+ 1 (* 2 3))
    public static String show(Ast.Expr expression) {
        return showCompactExpression(expression);
    }

    private static String showCompactExpression(Ast.Expr expression) {
        return switch (expression) {

            case Ast.IntLit n ->
                    String.valueOf(n.value());

            case Ast.FloatLit f ->
                    String.valueOf(f.value());

            case Ast.StringLit s ->
                    "\"" + s.value() + "\"";

            case Ast.VarRef v ->
                    v.name();

            case Ast.UnaryOp u ->
                    "(" + u.op() + " "
                    + showCompactExpression(u.operand()) + ")";

            case Ast.BinaryOp b ->
                    "(" + b.op() + " "
                    + showCompactExpression(b.left()) + " "
                    + showCompactExpression(b.right()) + ")";

            case Ast.CallExpr c ->
                    "(" + c.name()
                    + (c.args().isEmpty() ? "" : " "
                    + c.args().stream()
                        .map(AstPrinter::showCompactExpression)
                        .collect(Collectors.joining(" ")))
                    + ")";
        };
    }

    private static String showStatement(
            Ast.Stmt statement,
            String indent) {

        StringBuilder result = new StringBuilder();

        switch (statement) {

            case Ast.VarDecl d -> {
                result.append(indent)
                        .append("Declaration(")
                        .append(d.varType())
                        .append(" ")
                        .append(d.name())
                        .append(")\n");

                result.append(showExpression(
                        d.init(), indent + "  "));
            }

            case Ast.Assign a -> {
                result.append(indent)
                        .append("Assignment(")
                        .append(a.name())
                        .append(")\n");

                result.append(showExpression(
                        a.value(), indent + "  "));
            }

            case Ast.Block b -> {
                result.append(indent).append("Block\n");

                for (Ast.Stmt child : b.statements()) {
                    result.append(showStatement(
                            child, indent + "  "));
                }
            }

            case Ast.If i -> {
                result.append(indent).append("If\n");

                result.append(indent)
                        .append("  Condition:\n");

                result.append(showExpression(
                        i.cond(), indent + "    "));

                result.append(indent)
                        .append("  Then:\n");

                result.append(showStatement(
                        i.thenBranch(), indent + "    "));

                if (i.elseBranch() != null) {
                    result.append(indent)
                            .append("  Else:\n");

                    result.append(showStatement(
                            i.elseBranch(), indent + "    "));
                }
            }

            case Ast.While w -> {
                result.append(indent).append("While\n");

                result.append(indent)
                        .append("  Condition:\n");

                result.append(showExpression(
                        w.cond(), indent + "    "));

                result.append(indent)
                        .append("  Body:\n");

                result.append(showStatement(
                        w.body(), indent + "    "));
            }

            case Ast.Break b ->
                    result.append(indent).append("Break\n");

            case Ast.BattleCommand command -> {
                result.append(indent)
                        .append("Command(")
                        .append(command.commandName())
                        .append(")\n");

                for (Ast.Expr argument : command.arguments()) {
                    result.append(showExpression(
                            argument, indent + "  "));
                }
            }
        }

        return result.toString();
    }

    private static String showExpression(
            Ast.Expr expression,
            String indent) {

        return switch (expression) {

            case Ast.IntLit n ->
                    indent + "Int(" + n.value() + ")\n";

            case Ast.FloatLit f ->
                    indent + "Float(" + f.value() + ")\n";

            case Ast.StringLit s ->
                    indent + "String(\"" + s.value() + "\")\n";

            case Ast.VarRef v ->
                    indent + "Variable(" + v.name() + ")\n";

            case Ast.UnaryOp u ->
                    indent + "Unary(" + u.op() + ")\n"
                    + showExpression(u.operand(), indent + "  ");

            case Ast.BinaryOp b ->
                    indent + "Binary(" + b.op() + ")\n"
                    + showExpression(b.left(), indent + "  ")
                    + showExpression(b.right(), indent + "  ");

            case Ast.CallExpr c ->
                    indent + "Call(" + c.name() + ")\n"
                    + c.args().stream()
                    .map(arg -> showExpression(
                            arg, indent + "  "))
                    .collect(Collectors.joining());
        };
    }
}

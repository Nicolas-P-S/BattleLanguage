package questscript.semantic;

import static questscript.ast.Type.FLOAT;
import static questscript.ast.Type.INT;
import static questscript.ast.Type.STRING;

import questscript.ast.Type;

/**
 * Sistema de tipos da QuestScript (tipagem estática e forte).
 *
 * <pre>
 *  Operação                         Resultado
 *  int  (+ - * /) int               int
 *  int/float (+ - * /) int/float    float   (int é promovido)
 *  int % int                        int
 *  string + string                  string  (concatenação)
 *  string + int, string * ...       ERRO
 *  numérico (< <= > >=) numérico    int     (1 = verdadeiro, 0 = falso)
 *  (== !=) entre numéricos ou entre strings   int
 *  int (&& ||) int                  int
 *  -numérico                        mesmo tipo
 *  !int                             int
 *
 *  Atribuição: destino = origem só se os tipos forem iguais
 *  ou se for float = int (promoção). int = float é ERRO (perda de precisão).
 * </pre>
 *
 * Não existe tipo booleano: condições de if/while devem ser int (0 = falso).
 */
public final class TypeRules {

    private TypeRules() {}

    public static boolean isAssignable(Type target, Type source) {
        if (target == Type.ERROR || source == Type.ERROR) return true; // erro já reportado
        return target == source || (target == FLOAT && source == INT);
    }

    /** Tipo do resultado de {@code a op b}, ou null se a operação for inválida. */
    public static Type binary(String op, Type a, Type b) {
        return switch (op) {
            case "+" -> (a == STRING && b == STRING) ? STRING : arithmetic(a, b);
            case "-", "*", "/" -> arithmetic(a, b);
            case "%" -> (a == INT && b == INT) ? INT : null;
            case "<", "<=", ">", ">=" -> (a.isNumeric() && b.isNumeric()) ? INT : null;
            case "==", "!=" -> ((a.isNumeric() && b.isNumeric()) || (a == STRING && b == STRING)) ? INT : null;
            case "&&", "||" -> (a == INT && b == INT) ? INT : null;
            default -> throw new IllegalArgumentException("operador binário desconhecido: " + op);
        };
    }

    /** Tipo do resultado de {@code op t}, ou null se a operação for inválida. */
    public static Type unary(String op, Type t) {
        return switch (op) {
            case "-" -> t.isNumeric() ? t : null;
            case "!" -> t == INT ? INT : null;
            default -> throw new IllegalArgumentException("operador unário desconhecido: " + op);
        };
    }

    private static Type arithmetic(Type a, Type b) {
        if (!a.isNumeric() || !b.isNumeric()) return null;
        return (a == FLOAT || b == FLOAT) ? FLOAT : INT;
    }
}

package semantic;

import ast.Tipo;
import static ast.Tipo.FLOAT;
import static ast.Tipo.INT;
import static ast.Tipo.STRING;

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
public final class RegrasTipos {

    private RegrasTipos() {}


    public static boolean atribuivel(Tipo destino, Tipo origem) {
        if (destino == Tipo.ERRO || origem == Tipo.ERRO) return true; // erro já reportado
        return destino == origem || (destino == FLOAT && origem == INT);
    }


    public static Tipo binaria(String op, Tipo a, Tipo b) {
        return switch (op) {
            case "+" -> (a == STRING && b == STRING) ? STRING : aritmetica(a, b);
            case "-", "*", "/" -> aritmetica(a, b);
            case "%" -> (a == INT && b == INT) ? INT : null;
            case "<", "<=", ">", ">=" -> (a.numerico() && b.numerico()) ? INT : null;
            case "==", "!=" -> ((a.numerico() && b.numerico()) || (a == STRING && b == STRING)) ? INT : null;
            case "&&", "||" -> (a == INT && b == INT) ? INT : null;
            default -> throw new IllegalArgumentException("operador binário desconhecido: " + op);
        };
    }

   
    public static Tipo unaria(String op, Tipo t) {
        return switch (op) {
            case "-" -> t.numerico() ? t : null;
            case "!" -> t == INT ? INT : null;
            default -> throw new IllegalArgumentException("operador unário desconhecido: " + op);
        };
    }

    private static Tipo aritmetica(Tipo a, Tipo b) {
        if (!a.numerico() || !b.numerico()) return null;
        return (a == FLOAT || b == FLOAT) ? FLOAT : INT;
    }
}

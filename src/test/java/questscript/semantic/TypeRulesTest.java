package questscript.semantic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static questscript.ast.Type.FLOAT;
import static questscript.ast.Type.INT;
import static questscript.ast.Type.STRING;

import org.junit.jupiter.api.Test;

class TypeRulesTest {

    @Test
    void arithmetic() {
        assertEquals(INT, TypeRules.binary("+", INT, INT));
        assertEquals(FLOAT, TypeRules.binary("*", INT, FLOAT));   // dano * crítico
        assertEquals(FLOAT, TypeRules.binary("/", FLOAT, FLOAT));
        assertEquals(STRING, TypeRules.binary("+", STRING, STRING));
        assertNull(TypeRules.binary("+", STRING, INT));
        assertNull(TypeRules.binary("-", STRING, STRING));
        assertNull(TypeRules.binary("%", FLOAT, INT));
    }

    @Test
    void comparisonAndLogic() {
        assertEquals(INT, TypeRules.binary(">", FLOAT, INT));
        assertEquals(INT, TypeRules.binary("==", STRING, STRING));
        assertNull(TypeRules.binary("<", STRING, STRING));
        assertNull(TypeRules.binary("==", STRING, INT));
        assertEquals(INT, TypeRules.binary("&&", INT, INT));
        assertNull(TypeRules.binary("||", FLOAT, INT));
    }

    @Test
    void assignment() {
        assertTrue(TypeRules.isAssignable(FLOAT, INT));
        assertFalse(TypeRules.isAssignable(INT, FLOAT));
        assertFalse(TypeRules.isAssignable(STRING, INT));
        assertTrue(TypeRules.isAssignable(STRING, STRING));
    }

    @Test
    void unary() {
        assertEquals(FLOAT, TypeRules.unary("-", FLOAT));
        assertNull(TypeRules.unary("-", STRING));
        assertEquals(INT, TypeRules.unary("!", INT));
        assertNull(TypeRules.unary("!", FLOAT));
    }
}

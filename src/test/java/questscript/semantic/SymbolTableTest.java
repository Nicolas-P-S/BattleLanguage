package questscript.semantic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import questscript.ast.Type;

class SymbolTableTest {

    @Test
    void lookupGoesFromInnermostToOutermostScope() {
        var t = new SymbolTable();
        t.declare(new Symbol("hp", Type.INT, 1));
        t.openScope();
        t.declare(new Symbol("hp", Type.FLOAT, 3));
        assertEquals(Type.FLOAT, t.lookup("hp").type());
        t.closeScope();
        assertEquals(Type.INT, t.lookup("hp").type());
    }

    @Test
    void declaringTwiceInSameScopeReturnsExisting() {
        var t = new SymbolTable();
        assertNull(t.declare(new Symbol("x", Type.INT, 1)));
        Symbol existing = t.declare(new Symbol("x", Type.STRING, 2));
        assertNotNull(existing);
        assertEquals(1, existing.declarationLine());
    }

    @Test
    void symbolDisappearsWhenScopeCloses() {
        var t = new SymbolTable();
        t.openScope();
        t.declare(new Symbol("tmp", Type.INT, 1));
        assertEquals(2, t.depth());
        t.closeScope();
        assertNull(t.lookup("tmp"));
    }

    @Test
    void cannotCloseGlobalScope() {
        assertThrows(IllegalStateException.class, () -> new SymbolTable().closeScope());
    }
}

package semantic;

import static ast.Tipo.FLOAT;
import static ast.Tipo.INT;
import static ast.Tipo.STRING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RegrasTiposTest {

    @Test
    void aritmetica() {
        assertEquals(INT, RegrasTipos.binaria("+", INT, INT));
        assertEquals(FLOAT, RegrasTipos.binaria("*", INT, FLOAT));   // dano * crítico
        assertEquals(FLOAT, RegrasTipos.binaria("/", FLOAT, FLOAT));
        assertEquals(STRING, RegrasTipos.binaria("+", STRING, STRING));
        assertNull(RegrasTipos.binaria("+", STRING, INT));
        assertNull(RegrasTipos.binaria("-", STRING, STRING));
        assertNull(RegrasTipos.binaria("%", FLOAT, INT));
    }

    @Test
    void comparacaoELogica() {
        assertEquals(INT, RegrasTipos.binaria(">", FLOAT, INT));
        assertEquals(INT, RegrasTipos.binaria("==", STRING, STRING));
        assertNull(RegrasTipos.binaria("<", STRING, STRING));
        assertNull(RegrasTipos.binaria("==", STRING, INT));
        assertEquals(INT, RegrasTipos.binaria("&&", INT, INT));
        assertNull(RegrasTipos.binaria("||", FLOAT, INT));
    }

    @Test
    void atribuicao() {
        assertTrue(RegrasTipos.atribuivel(FLOAT, INT));
        assertFalse(RegrasTipos.atribuivel(INT, FLOAT));
        assertFalse(RegrasTipos.atribuivel(STRING, INT));
        assertTrue(RegrasTipos.atribuivel(STRING, STRING));
    }

    @Test
    void unaria() {
        assertEquals(FLOAT, RegrasTipos.unaria("-", FLOAT));
        assertNull(RegrasTipos.unaria("-", STRING));
        assertEquals(INT, RegrasTipos.unaria("!", INT));
        assertNull(RegrasTipos.unaria("!", FLOAT));
    }
}

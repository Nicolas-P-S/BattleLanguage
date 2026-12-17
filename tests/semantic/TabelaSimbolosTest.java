package semantic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ast.Tipo;
import org.junit.jupiter.api.Test;

class TabelaSimbolosTest {

    @Test
    void buscaDoEscopoMaisInternoParaOMaisExterno() {
        var t = new TabelaSimbolos();
        t.declarar(new Simbolo("hp", Tipo.INT, 1));
        t.abrirEscopo();
        t.declarar(new Simbolo("hp", Tipo.FLOAT, 3));
        assertEquals(Tipo.FLOAT, t.buscar("hp").tipo());
        t.fecharEscopo();
        assertEquals(Tipo.INT, t.buscar("hp").tipo());
    }

    @Test
    void declararDuasVezesNoMesmoEscopoDevolveOExistente() {
        var t = new TabelaSimbolos();
        assertNull(t.declarar(new Simbolo("x", Tipo.INT, 1)));
        Simbolo existente = t.declarar(new Simbolo("x", Tipo.STRING, 2));
        assertNotNull(existente);
        assertEquals(1, existente.linhaDeclaracao());
    }

    @Test
    void simboloSomeAoFecharEscopo() {
        var t = new TabelaSimbolos();
        t.abrirEscopo();
        t.declarar(new Simbolo("tmp", Tipo.INT, 1));
        assertEquals(2, t.profundidade());
        t.fecharEscopo();
        assertNull(t.buscar("tmp"));
    }

    @Test
    void naoFechaOEscopoGlobal() {
        assertThrows(IllegalStateException.class, () -> new TabelaSimbolos().fecharEscopo());
    }
}

package semantic;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;

/*
 * Tabela de símbolos com escopos aninhados, implementada como uma pilha.

 */
public class TabelaSimbolos {

    private final Deque<Map<String, Simbolo>> escopos = new ArrayDeque<>();

    public TabelaSimbolos() {
        abrirEscopo(); // escopo global
    }

    public void abrirEscopo() {
        escopos.push(new LinkedHashMap<>());
    }

    public void fecharEscopo() {
        if (escopos.size() == 1) {
            throw new IllegalStateException("não é possível fechar o escopo global");
        }
        escopos.pop();
    }

    /** 1 = só o escopo global. */
    public int profundidade() {
        return escopos.size();
    }

    /**
     * Declara o símbolo no escopo atual.
     *
     * @return null se deu certo; 
     */
    public Simbolo declarar(Simbolo simbolo) {
        Map<String, Simbolo> atual = escopos.peek();
        Simbolo existente = atual.get(simbolo.nome());
        if (existente != null) return existente;
        atual.put(simbolo.nome(), simbolo);
        return null;
    }

    /** Procura do escopo mais interno ao mais externo. */
    public Simbolo buscar(String nome) {
        for (Map<String, Simbolo> escopo : escopos) { 
            Simbolo s = escopo.get(nome);
            if (s != null) return s;
        }
        return null;
    }
}

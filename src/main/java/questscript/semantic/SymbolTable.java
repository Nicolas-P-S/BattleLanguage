package questscript.semantic;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;

/** Tabela de símbolos com escopos aninhados, implementada como uma pilha. */
public class SymbolTable {

    private final Deque<Map<String, Symbol>> scopes = new ArrayDeque<>();

    public SymbolTable() {
        openScope(); // escopo global
    }

    public void openScope() {
        scopes.push(new LinkedHashMap<>());
    }

    public void closeScope() {
        if (scopes.size() == 1) {
            throw new IllegalStateException("não é possível fechar o escopo global");
        }
        scopes.pop();
    }

    /** 1 = só o escopo global. */
    public int depth() {
        return scopes.size();
    }

    /**
     * Declara o símbolo no escopo atual.
     *
     * @return null se deu certo; o símbolo já existente neste escopo, se for redeclaração
     */
    public Symbol declare(Symbol symbol) {
        Map<String, Symbol> current = scopes.peek();
        Symbol existing = current.get(symbol.name());
        if (existing != null) return existing;
        current.put(symbol.name(), symbol);
        return null;
    }

    /** Procura do escopo mais interno ao mais externo; null se não existir. */
    public Symbol lookup(String name) {
        for (Map<String, Symbol> scope : scopes) {
            Symbol s = scope.get(name);
            if (s != null) return s;
        }
        return null;
    }
}

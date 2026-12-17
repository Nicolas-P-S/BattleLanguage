package semantic;

import ast.Tipo;

/** Entrada da tabela de símbolos: uma variável declarada. */
public record Simbolo(String nome, Tipo tipo, int linhaDeclaracao) {}

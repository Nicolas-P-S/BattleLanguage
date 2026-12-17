package questscript.semantic;

import questscript.ast.Type;

/** Entrada da tabela de símbolos: uma variável declarada. */
public record Symbol(String name, Type type, int declarationLine) {}

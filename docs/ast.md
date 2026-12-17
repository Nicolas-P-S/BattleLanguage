# Contrato da AST - QuestScript

Este documento define os nós produzidos pelo parser (Pessoa 1) e consumidos
pelo analisador semântico (Pessoa 2) e pelo interpretador (Pessoa 3).
Mudanças aqui exigem aviso e aprovação das 3 pessoas (via PR).

## Regras gerais

- Existe **uma única AST** para o projeto todo: `questscript.ast.Ast` (`src/main/java/questscript/ast/Ast.java`).
  Parser, análise semântica e interpretador usam exatamente estes nós.
- Todo nó possui `line` e `col`, ambos **1-based** (como os editores mostram).
  Em `BinaryOp` a posição é a do operador; nos demais, a do primeiro token.
- Tipos da linguagem: `int`, `float`, `string`, representados pelo enum `questscript.ast.Type`
  (`INT`, `FLOAT`, `STRING`; `ERROR` é de uso interno da análise semântica e nunca vem do parser).
- Os nós são `record`s Java (imutáveis). `Stmt` e `Expr` são `sealed`: `switch` com
  pattern matching avisa se faltar um nó.
- A análise semântica **não altera** a AST; ela só devolve a lista de erros
  (`List<CompileError>`, cada um com fase, linha e coluna).

## Nó raiz

| Nó | Campos |
|----|--------|
| `Program` | `statements: List<Stmt>` |

## Comandos (Stmt)

| Nó | Campos | Observações |
|----|--------|-------------|
| `VarDecl` | `varType: Type`, `name: String`, `init: Expr` | `int hp = 100;` |
| `Assign` | `name: String`, `value: Expr` | `hp = hp - 10;` |
| `Block` | `statements: List<Stmt>` | `{ ... }` |
| `If` | `cond: Expr`, `thenBranch: Stmt`, `elseBranch: Stmt` | `elseBranch` é `null` se não houver else |
| `While` | `cond: Expr`, `body: Stmt` | |
| `PersonagemCall` * | `name: Expr`, `hp: Expr` | `personagem("Dragão", 150);` cria o personagem na tabela |
| `AtacarCall` * | `attacker: Expr`, `target: Expr`, `baseDamage: Expr`, `multiplier: Expr` | |
| `CurarCall` * | `target: Expr`, `amount: Expr` | |
| `LogCall` * | `narration: Expr`, `turn: Expr` | |

\* Os quatro comandos nativos implementam `BattleCommand` (também `sealed`), que expõe
`commandName()` e `arguments()`. Isso permite validar assinaturas de forma genérica.

## Expressões (Expr)

| Nó | Campos | Observações |
|----|--------|-------------|
| `BinaryOp` | `op: String`, `left: Expr`, `right: Expr` | ops: `+ - * / % < <= > >= == != && \|\|` |
| `UnaryOp` | `op: String`, `operand: Expr` | ops: `-`, `!` |
| `IntLit` | `value: int` | fora do intervalo de `int` é erro de sintaxe |
| `FloatLit` | `value: double` | |
| `StringLit` | `value: String` | sem as aspas, escapes (`\"` `\\` `\n` `\t`) já resolvidos |
| `VarRef` | `name: String` | |
| `CallExpr` | `name: String`, `args: List<Expr>` | função nativa em expressão, ex.: `vida("Dragão")` |

Parênteses não geram nó: `(a + b)` produz apenas o `BinaryOp` interno.

## Assinaturas dos comandos nativos (para a Pessoa 2 validar)

| Comando | Argumentos esperados |
|---------|----------------------|
| `personagem` | `(string, int)` |
| `atacar` | `(string, string, int, float)` |
| `curar` | `(string, int)` |
| `log_batalha` | `(string, int)` |
| `vida` (função, usada em expressões) | `(string) -> int` |

## Regras de tipo (implementadas em `semantic/TypeRules.java`)

- `int op int` -> `int` (inclusive `/`, que é **divisão inteira**: o interpretador deve fazer o mesmo);
  qualquer operação aritmética com `float` -> `float`. `%` só entre `int`.
- `string + string` -> concatenação; qualquer outra operação com `string` é erro.
- Comparações (`< <= > >= == !=`) e `&& || !` resultam em `int` (1 = verdadeiro, 0 = falso). Não existe tipo `bool`.
- `if`/`while`: a condição deve ser `int`.
- Atribuição/inicialização: o tipo do valor deve ser igual ao declarado
  (único cast permitido: `int` -> `float`).

## Precedência (da maior para a menor)

1. Unários: `-`, `!`
2. `*  /  %`
3. `+  -`
4. `<  <=  >  >=`
5. `==  !=`
6. `&&`
7. `||`

## Exemplo

Código:

```
int dano = 15 + turno * 2;
```

AST:

```
VarDecl(varType=INT, name=dano,
  init=BinaryOp(+,
    IntLit(15),
    BinaryOp(*, VarRef(turno), IntLit(2))))
```

## Questões em aberto

- [x] Não existe `bool`: usa-se `int` 0/1.
- [x] `int / int` é divisão inteira (resultado `int`).
- [x] `atacar`/`curar`/`vida` aceitam variável `string` como nome; só nomes literais são conferidos na análise (o resto, na execução).
- [x] Personagens são criados pelo comando `personagem(nome, hp)`; o HP é lido com `vida(nome)`.
- [x] Variável e função não conflitam: `vida(...)` é sempre uma chamada; `int vida = 1;` é permitido.
- [x] Declaração sem chaves (`while (c) int x = 1;`) fica no escopo do próprio `if`/`while`.

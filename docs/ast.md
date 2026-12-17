# Contrato da AST - QuestScript

Este documento define os nós produzidos pelo parser (Pessoa 1) e consumidos
pelo analisador semântico (Pessoa 2) e pelo interpretador (Pessoa 3).
Mudanças aqui exigem aviso e aprovação das 3 pessoas (via PR).

## Regras gerais

- Todo nó possui `line` e `col`, ambos **1-based** (como os editores mostram).
  Em `BinaryOp` a posição é a do operador; nos demais, a do primeiro token.
- Tipos da linguagem: `int`, `float`, `string`.
- Os nós são `record`s Java (imutáveis) definidos em `src/ast/Ast.java`.
  Não existe campo `inferred_type`: a Pessoa 2 guarda os tipos numa tabela lateral
  `IdentityHashMap<Ast.Expr, Type>` (identity, pois dois `IntLit(1)` são `equals`
  mas são nós diferentes). A Pessoa 3 consulta essa tabela.
- `Stmt` e `Expr` são `sealed`: `switch` com pattern matching avisa se faltar um nó.

## Nó raiz

| Nó | Campos |
|----|--------|
| `Program` | `statements: List<Stmt>` |

## Comandos (Stmt)

| Nó | Campos | Observações |
|----|--------|-------------|
| `VarDecl` | `varType: String`, `name: String`, `init: Expr` | `int hp = 100;` |
| `Assign` | `name: String`, `value: Expr` | `hp = hp - 10;` |
| `Block` | `statements: List<Stmt>` | `{ ... }` |
| `If` | `cond: Expr`, `thenBranch: Stmt`, `elseBranch: Stmt` | `elseBranch` é `null` se não houver else |
| `While` | `cond: Expr`, `body: Stmt` | |
| `PersonagemCall` | `name: Expr`, `hp: Expr` | `personagem("Dragão", 150);` cria o personagem na tabela |
| `AtacarCall` | `attacker: Expr`, `target: Expr`, `baseDamage: Expr`, `multiplier: Expr` | |
| `CurarCall` | `target: Expr`, `amount: Expr` | |
| `LogCall` | `narration: Expr`, `turn: Expr` | |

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

## Regras de tipo sugeridas (decisão a confirmar com a P2)

- `int op int` -> `int`; qualquer operação com `float` -> `float`.
- `/` entre `int` e `int`: definir se é divisão inteira ou float.
- `string + string` -> concatenação (opcional); demais operações com string são erro.
- Comparações (`< <= > >= == !=`) e `&& || !` -> resultado tratado como booleano
  (representado como `int` 0/1, ou criar tipo `bool`; decidir em grupo).
- `if`/`while`: a condição deve ser comparação ou expressão `int`.
- Atribuição: o tipo do valor deve ser igual ao declarado (único cast permitido:
  `int` -> `float`).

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
VarDecl(var_type=int, name=dano,
  init=BinaryOp(+,
    IntLit(15),
    BinaryOp(*, VarRef(turno), IntLit(2))))
```

## Questões em aberto

- [ ] Existe tipo `bool` ou usamos `int` 0/1?
- [ ] Divisão inteira ou float para `int / int`?
- [ ] `atacar` aceita variáveis de nome de personagem ou só literais string?
- [x] Personagens são criados pelo comando `personagem(nome, hp)`; o HP é lido com `vida(nome)`.
- [ ] Variáveis e funções (`vida`) compartilham o mesmo namespace? (decisão da P2)
- [ ] Declaração sem bloco (`while (c) int x = 1;`) é permitida pela gramática; a P2 define o escopo.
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
| `Break` | `-` | Só pode aparecer dentro de `while`. |
| `CharacterCall` * | `name: Expr`, `hp: Expr` | `character("Dragon", 150);` cria o personagem na tabela |
| `PlayerCall` * | `name: Expr` | `player("Hero");` marca personagem criado como jogador |
| `AttackCall` * | `attacker: Expr`, `target: Expr`, `baseDamage: Expr`, `multiplier: Expr` | |
| `HealCall` * | `target: Expr`, `amount: Expr` | |
| `LogCall` * | `narration: Expr`, `turn: Expr` | |

\* Os cinco comandos nativos implementam `BattleCommand` (também `sealed`), que expõe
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
| `CallExpr` | `name: String`, `args: List<Expr>` | função nativa em expressão, ex.: `health("Dragon")` |

Parênteses não geram nó: `(a + b)` produz apenas o `BinaryOp` interno.

## Assinaturas dos comandos nativos (para a Pessoa 2 validar)

| Comando | Argumentos esperados |
|---------|----------------------|
| `character` | `(string, int)` |
| `player` | `(string)` |
| `attack` | `(string, string, int, float)` |
| `heal` | `(string, int)` |
| `log_battle` | `(string, int)` |
| `health` (função, usada em expressões) | `(string) -> int` |

`player(name)` designa um personagem existente como o jogador; deve ser usado uma vez
por execução. Ao chegar a 0 HP, o jogador encerra a execução com game over. A cura não ultrapassa
o HP inicial, e o dano de `base_damage * multiplier` é arredondado para o inteiro
mais próximo antes de ser aplicado ao HP.

## Regras de tipo (implementadas em `src/main/java/questscript/semantic/TypeRules.java`)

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
- [x] `attack`/`heal`/`health` aceitam variável `string` como nome; só nomes literais são conferidos na análise (o resto, na execução).
- [x] Personagens são criados pelo comando `character(name, hp)`; `player(name)` designa o jogador; o HP é lido com `health(name)`.
- [x] Variável e função não conflitam: `health(...)` é sempre uma chamada; `int health = 1;` é permitido.
- [x] Declaração sem chaves (`while (c) int x = 1;`) fica no escopo do próprio `if`/`while`.

# BattleLanguage — QuestScript

**BattleLanguage** é um projeto acadêmico de desenvolvimento de uma linguagem de programação própria, chamada **QuestScript**, voltada à representação e execução de batalhas entre personagens.

O projeto utiliza conceitos fundamentais de construção de compiladores e interpretadores, incluindo análise léxica, análise sintática, construção de uma representação intermediária (AST), análise semântica e interpretação dos comandos.

## Objetivos

- Desenvolver uma linguagem de programação com sintaxe própria.
- Implementar as etapas de análise de um código-fonte.
- Trabalhar com estruturas de controle, variáveis e expressões.
- Criar comandos específicos para simular batalhas.
- Executar programas escritos em arquivos `.qs`.

## Tecnologias utilizadas

| Tecnologia | Finalidade |
|---|---|
| Java 21 | Implementação do projeto |
| ANTLR 4.13.2 | Geração do analisador léxico e sintático |
| Maven | Gerenciamento de dependências e build |
| JUnit 5 | Testes automatizados |

## Funcionamento

O processamento de um programa QuestScript segue as principais etapas de um interpretador:

1. **Análise léxica:** identifica os tokens presentes no código, como palavras-chave, identificadores, números, operadores e strings.
2. **Análise sintática:** verifica se os tokens seguem a gramática definida para a linguagem.
3. **Construção da AST:** transforma o código em uma Árvore Sintática Abstrata (*Abstract Syntax Tree*), que representa sua estrutura.
4. **Análise semântica:** verifica regras de significado, como declarações, tipos e utilização de variáveis.
5. **Interpretação:** percorre a representação do programa e executa suas instruções.

## Características da linguagem

### Tipos de dados

A linguagem possui os seguintes tipos:

- `int`: números inteiros.
- `float`: números decimais.
- `string`: textos.

### Estruturas de controle

QuestScript permite utilizar:

- Condicionais `if` e `else`.
- Laços de repetição `while`.
- Interrupção de laços com `break`.

### Operadores

A gramática contempla operadores aritméticos, relacionais e lógicos:

| Categoria | Operadores |
|---|---|
| Aritméticos | `+`, `-`, `*`, `/`, `%` |
| Relacionais | `<`, `<=`, `>`, `>=` |
| Igualdade | `==`, `!=` |
| Lógicos | `&&`, `||`, `!` |

### Funções e comandos nativos

A linguagem possui comandos específicos para a simulação de batalhas:

| Comando | Descrição |
|---|---|
| `character(nome, vida)` | Cria um personagem com sua vida inicial. |
| `player(nome)` | Define o personagem controlado pelo jogador. |
| `attack(atacante, alvo, dano, multiplicador)` | Executa um ataque entre personagens. |
| `heal(personagem, quantidade)` | Recupera pontos de vida. |
| `log_battle(mensagem, turno)` | Registra uma mensagem relacionada à batalha. |
| `health(personagem)` | Consulta a vida atual de um personagem. |

## Exemplo de código

O exemplo abaixo demonstra a criação de personagens, a definição do jogador, a execução de ataques e a recuperação de vida.

```javascript
character("Warrior", 100);
character("Mage", 80);

player("Warrior");

attack("Warrior", "Mage", 15, 1.5);
log_battle("The Warrior attacks the Mage!", 1);

heal("Mage", 20);
log_battle("The Mage heals.", 1);
```

### Exemplo com estrutura de repetição

Também é possível utilizar condições e laços para representar batalhas com vários turnos.

```javascript
character("Warrior", 100);
character("Dragon", 150);

player("Warrior");

int turn = 1;

while (health("Dragon") > 0) {
    attack("Warrior", "Dragon", 15 + turn * 2, 1.5);
    log_battle("The Warrior attacks!", turn);

    if (health("Warrior") < 40) {
        heal("Warrior", 30);
    }

    turn = turn + 1;
}
```

## Interface de execução

O projeto permite executar scripts pelo terminal através da classe principal `questscript.Main`.

A interface apresenta um menu interativo para executar os exemplos disponíveis ou carregar um arquivo `.qs`.

Durante a execução, são apresentados os eventos da batalha e o estado dos personagens, incluindo seus pontos de vida.

O interpretador também possui mecanismos para interromper a execução em situações de derrota e limitar a quantidade de iterações de um laço `while`, evitando execuções indefinidas.

## Estrutura do projeto

```text
BattleLanguage/
│
├── docs/
│
├── examples/
│   ├── simple_battle.qs
│   └── boss_while.qs
│
├── src/
│   ├── main/
│   │   ├── antlr4/
│   │   │   └── questscript/
│   │   │       └── parser/
│   │   │           └── QuestScript.g4
│   │   │
│   │   └── java/
│   │       └── questscript/
│   │           ├── ast/
│   │           ├── interpreter/
│   │           ├── parser/
│   │           └── Main.java
│   │
│   └── test/
│       └── java/
│           └── questscript/
│
├── pom.xml
└── README.md
```

### Principais diretórios

- `ast/`: contém as estruturas que representam a Árvore Sintática Abstrata.
- `interpreter/`: responsável pela execução dos comandos e expressões.
- `parser/`: contém a integração com o ANTLR e a construção da AST.
- `src/main/antlr4/`: contém a gramática que define a sintaxe da QuestScript.
- `examples/`: reúne programas de exemplo escritos na linguagem.
- `src/test/`: contém os testes automatizados.

## Como executar

### Pré-requisitos

- Java JDK 21 ou superior.
- Apache Maven instalado.
- Uma IDE compatível com Java, como IntelliJ IDEA ou Visual Studio Code.

### 1. Clonar o repositório

```bash
git clone https://github.com/Nicolas-P-S/BattleLanguage.git
```

### 2. Entrar na pasta do projeto

```bash
cd BattleLanguage
```

### 3. Compilar e executar os testes

```bash
mvn clean test
```

### 4. Gerar o pacote do projeto

```bash
mvn package
```

### 5. Executar a aplicação

Abra o projeto na IDE, localize a classe:

```text
src/main/java/questscript/Main.java
```

Execute o método `main` para iniciar a aplicação.

Também é possível informar o caminho de um arquivo `.qs` como argumento de execução da classe principal, permitindo executar um script diretamente, sem abrir o menu interativo.

## Testes

O projeto utiliza **JUnit 5** para verificar o funcionamento de diferentes partes da linguagem, incluindo:

- Análise sintática.
- Regras semânticas.
- Tipos e operações.
- Tabela de símbolos.
- Integração entre parser e análise semântica.
- Comportamento do interpretador.
- Interface principal.

Para executar todos os testes:

```bash
mvn clean test
```

## Projeto acadêmico

BattleLanguage é um projeto desenvolvido no contexto da disciplina de Compiladores, com o objetivo de aplicar na prática os conceitos de construção de linguagens de programação, análise de código e interpretação.

**Repositório:** [Nicolas-P-S/BattleLanguage](https://github.com/Nicolas-P-S/BattleLanguage)
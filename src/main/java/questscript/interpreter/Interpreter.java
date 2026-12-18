
package questscript.interpreter;

import java.io.PrintStream;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import questscript.ast.Ast.*;
import questscript.ast.Type;
import questscript.errors.CompileError;

public final class Interpreter {

    public static final int DEFAULT_MAX_LOOP_ITERATIONS = 10_000;

    public enum Status {
        COMPLETED,
        GAME_OVER
    }

    public record CharacterSnapshot(int hp, int maxHp, boolean player) {}

    public record ExecutionResult(
            Status status,
            String playerName,
            Map<String, CharacterSnapshot> characters,
            boolean victory
    ) {
        public boolean gameOver() {
            return status == Status.GAME_OVER;
        }
    }

    private record Variable(Type type, Object value) {}

    private static final class CharacterState {
        private final int maxHp;
        private int hp;

        private CharacterState(int hp) {
            this.maxHp = hp;
            this.hp = hp;
        }
    }

    private final PrintStream output;
    private Deque<Map<String, Variable>> scopes;
    private Map<String, CharacterState> characters;
    private String playerName;

    private boolean gameOver;
    private boolean victory;
    private boolean breakRequested;

    private final int maxLoopIterations;

    public Interpreter() {
        this(System.out, DEFAULT_MAX_LOOP_ITERATIONS);
    }

    public Interpreter(PrintStream output) {
        this(output, DEFAULT_MAX_LOOP_ITERATIONS);
    }

    public Interpreter(PrintStream output, int maxLoopIterations) {
        if (maxLoopIterations < 1) {
            throw new IllegalArgumentException(
                    "maxLoopIterations deve ser maior que zero"
            );
        }

        this.output = output;
        this.maxLoopIterations = maxLoopIterations;
    }

    public ExecutionResult execute(Program program) {
        scopes = new ArrayDeque<>();
        scopes.push(new LinkedHashMap<>());

        characters = new LinkedHashMap<>();
        playerName = null;

        gameOver = false;
        victory = false;
        breakRequested = false;

        executeStatements(program.statements());

        if (playerName == null) {
            throw runtimeError(
                    program,
                    "nenhum personagem foi marcado como jogador; use player(name)"
            );
        }

        return result();
    }

    private void executeStatements(List<Stmt> statements) {
        for (Stmt statement : statements) {
            if (gameOver || victory || breakRequested) {
                return;
            }

            execute(statement);
        }
    }

    private void execute(Stmt statement) {
        switch (statement) {
            case VarDecl d -> declare(d);

            case Assign a -> assign(a);

            case Block b -> inScope(
                    () -> executeStatements(b.statements())
            );

            case If i -> {
                if (asInt(evaluate(i.cond()), i.cond()) != 0) {
                    executeBody(i.thenBranch());
                } else if (i.elseBranch() != null) {
                    executeBody(i.elseBranch());
                }
            }

            case While w -> {
                int iterations = 0;

                while (!gameOver
                        && !victory
                        && asInt(evaluate(w.cond()), w.cond()) != 0) {

                    if (++iterations > maxLoopIterations) {
                        throw runtimeError(
                                w,
                                "laço excedeu o limite de %d iterações",
                                maxLoopIterations
                        );
                    }

                    breakRequested = false;
                    executeBody(w.body());

                    if (breakRequested) {
                        breakRequested = false;
                        break;
                    }
                }
            }

            case Break b -> breakRequested = true;

            case BattleCommand command -> executeCommand(command);
        }
    }

    private void executeBody(Stmt body) {
        if (body instanceof Block) {
            execute(body);
        } else {
            inScope(() -> execute(body));
        }
    }

    private void declare(VarDecl declaration) {
        Object value = convertForType(
                declaration.varType(),
                evaluate(declaration.init()),
                declaration
        );

        Map<String, Variable> current = scopes.peek();

        if (current.containsKey(declaration.name())) {
            throw runtimeError(
                    declaration,
                    "variável '%s' já foi declarada neste escopo",
                    declaration.name()
            );
        }

        current.put(
                declaration.name(),
                new Variable(declaration.varType(), value)
        );
    }

    private void assign(Assign assignment) {
        Object value = evaluate(assignment.value());

        for (Map<String, Variable> scope : scopes) {
            Variable variable = scope.get(assignment.name());

            if (variable != null) {
                scope.put(
                        assignment.name(),
                        new Variable(
                                variable.type(),
                                convertForType(variable.type(), value, assignment)
                        )
                );

                return;
            }
        }

        throw runtimeError(
                assignment,
                "variável '%s' não declarada",
                assignment.name()
        );
    }

    private void executeCommand(BattleCommand command) {
        switch (command) {
            case CharacterCall c -> createCharacter(c);
            case PlayerCall p -> selectPlayer(p);
            case AttackCall a -> attack(a);
            case HealCall h -> heal(h);
            case LogCall l -> log(l);
        }
    }

    // =========================================================
    // PERSONAGENS
    // =========================================================

    private void createCharacter(CharacterCall command) {
        String name = asString(
                evaluate(command.name()),
                command.name()
        );

        int hp = asInt(
                evaluate(command.hp()),
                command.hp()
        );

        if (hp <= 0) {
            throw runtimeError(
                    command,
                    "character: hp inicial deve ser maior que zero"
            );
        }

        if (characters.containsKey(name)) {
            throw runtimeError(
                    command,
                    "character: '%s' já existe",
                    name
            );
        }

        // Harllem recebe o dobro do HP inicial informado.
        if (name.equalsIgnoreCase("Harllem")) {
            try {
                hp = Math.multiplyExact(hp, 2);
            } catch (ArithmeticException e) {
                throw runtimeError(
                        command,
                        "HP de Harllem excede o limite permitido"
                );
            }

            output.println();
            output.println("════════════════════════════════════");
            output.println("        UM DESAFIANTE SURGIU!");
            output.println("             HARLLEM");
            output.println("════════════════════════════════════");
            output.println("Harllem entrou na batalha com HP aumentado!");
            output.println();
        }

        characters.put(name, new CharacterState(hp));
    }

    private void selectPlayer(PlayerCall command) {
        String name = asString(
                evaluate(command.name()),
                command.name()
        );

        CharacterState character = character(name, command);

        if (playerName != null) {
            throw runtimeError(
                    command,
                    "player: somente um personagem pode ser marcado como jogador"
            );
        }

        playerName = name;
        gameOver = character.hp == 0;
    }

    // =========================================================
    // COMBATE
    // =========================================================

    private void attack(AttackCall command) {
        if (playerName == null) {
            throw runtimeError(
                    command,
                    "use player(name) to designate the player before combat"
            );
        }

        String attackerName = asString(
                evaluate(command.attacker()),
                command.attacker()
        );

        String targetName = asString(
                evaluate(command.target()),
                command.target()
        );

        int baseDamage = asInt(
                evaluate(command.baseDamage()),
                command.baseDamage()
        );

        double multiplier = asDouble(
                evaluate(command.multiplier()),
                command.multiplier()
        );

        CharacterState attacker = character(attackerName, command);
        CharacterState target = character(targetName, command);

        if (attacker == target) {
            throw runtimeError(
                    command,
                    "attack: um personagem não pode atacar a si mesmo"
            );
        }

        if (baseDamage < 0 || multiplier < 0 || !Double.isFinite(multiplier)) {
            throw runtimeError(
                    command,
                    "attack: dano base e multiplicador devem ser não negativos e finitos"
            );
        }

        if (attacker.hp <= 0) {
            output.println(attackerName + " não pode atacar porque foi derrotado.");
            return;
        }

        if (target.hp <= 0) {
            output.println(targetName + " já foi derrotado.");
            return;
        }

        long damage = Math.round(
                checkedDouble(baseDamage * multiplier, command)
        );

        // Narração de ataque crítico.
        if (multiplier >= 2.0) {
            output.println();
            output.println(">>> ATAQUE CRÍTICO! <<<");
            output.println(attackerName + " realizou um golpe poderoso contra "
                    + targetName + "!");
        } else {
            output.println();
            output.println(attackerName + " atacou " + targetName + "!");
        }

        target.hp = (int) Math.max(
                0L,
                (long) target.hp - damage
        );

        output.println("Dano causado: " + damage);
        output.println(
                targetName + " HP: " + target.hp + "/" + target.maxHp
        );

        // Verifica se o jogador foi derrotado.
        if (targetName.equals(playerName) && target.hp == 0) {
            gameOver = true;

            output.println();
            output.println("════════════════════════════════════");
            output.println("              GAME OVER");
            output.println("       " + playerName + " foi derrotado!");
            output.println("════════════════════════════════════");

            return;
        }

        // Verifica se todos os adversários foram derrotados.
        checkVictory();
    }

    private void checkVictory() {
        if (playerName == null) {
            return;
        }

        boolean hasEnemies = characters.entrySet()
                .stream()
                .anyMatch(entry -> !entry.getKey().equals(playerName));

        boolean allEnemiesDefeated = characters.entrySet()
                .stream()
                .filter(entry -> !entry.getKey().equals(playerName))
                .allMatch(entry -> entry.getValue().hp == 0);

        if (hasEnemies && allEnemiesDefeated) {
            victory = true;

            output.println();
            output.println("════════════════════════════════════");
            output.println("             VITÓRIA!");
            output.println("       TODOS OS ADVERSÁRIOS");
            output.println("          FORAM DERROTADOS!");
            output.println("════════════════════════════════════");
        }
    }

    private void heal(HealCall command) {
        String targetName = asString(
                evaluate(command.target()),
                command.target()
        );

        int amount = asInt(
                evaluate(command.amount()),
                command.amount()
        );

        if (amount < 0) {
            throw runtimeError(
                    command,
                    "heal: amount não pode ser negativa"
            );
        }

        CharacterState target = character(targetName, command);

        if (target.hp == 0) {
            output.println(targetName + " não pode ser curado porque foi derrotado.");
            return;
        }

        int previousHp = target.hp;

        target.hp = (int) Math.min(
                target.maxHp,
                (long) target.hp + amount
        );

        int healed = target.hp - previousHp;

        output.println(
                targetName + " recuperou " + healed + " HP!"
        );

        output.println(
                targetName + " HP: " + target.hp + "/" + target.maxHp
        );
    }

    private void log(LogCall command) {
        String narration = asString(
                evaluate(command.narration()),
                command.narration()
        );

        int turn = asInt(
                evaluate(command.turn()),
                command.turn()
        );

        if (turn < 0) {
            throw runtimeError(
                    command,
                    "log_battle: turn não pode ser negativo"
            );
        }

        output.printf("[Turn %d] %s%n", turn, narration);
    }

    // =========================================================
    // AVALIAÇÃO DE EXPRESSÕES
    // =========================================================

    private Object evaluate(Expr expression) {
        return switch (expression) {
            case IntLit literal -> literal.value();

            case FloatLit literal -> checkedDouble(
                    literal.value(),
                    literal
            );

            case StringLit literal -> literal.value();

            case VarRef reference -> variable(reference);

            case UnaryOp unary -> evaluateUnary(unary);

            case BinaryOp binary -> evaluateBinary(binary);

            case CallExpr call -> evaluateCall(call);
        };
    }

    private Object evaluateUnary(UnaryOp expression) {
        Object value = evaluate(expression.operand());

        return switch (expression.op()) {
            case "-" -> {
                if (value instanceof Integer integer) {
                    try {
                        yield Math.negateExact(integer);
                    } catch (ArithmeticException e) {
                        throw runtimeError(
                                expression,
                                "estouro na operação com int"
                        );
                    }
                }

                yield checkedDouble(
                        -asDouble(value, expression),
                        expression
                );
            }

            case "!" -> asInt(value, expression) == 0 ? 1 : 0;

            default -> throw runtimeError(
                    expression,
                    "operador unário desconhecido: %s",
                    expression.op()
            );
        };
    }

    private Object evaluateBinary(BinaryOp expression) {
        Object left = evaluate(expression.left());

        if (expression.op().equals("&&")
                && asInt(left, expression.left()) == 0) {
            return 0;
        }

        if (expression.op().equals("||")
                && asInt(left, expression.left()) != 0) {
            return 1;
        }

        Object right = evaluate(expression.right());

        return switch (expression.op()) {
            case "&&" -> asInt(right, expression.right()) != 0 ? 1 : 0;

            case "||" -> asInt(right, expression.right()) != 0 ? 1 : 0;

            case "+" -> add(left, right, expression);

            case "-" -> arithmetic(left, right, expression, '-');

            case "*" -> arithmetic(left, right, expression, '*');

            case "/" -> arithmetic(left, right, expression, '/');

            case "%" -> arithmetic(left, right, expression, '%');

            case "<" -> compare(left, right, expression) < 0 ? 1 : 0;

            case "<=" -> compare(left, right, expression) <= 0 ? 1 : 0;

            case ">" -> compare(left, right, expression) > 0 ? 1 : 0;

            case ">=" -> compare(left, right, expression) >= 0 ? 1 : 0;

            case "==" -> equal(left, right, expression) ? 1 : 0;

            case "!=" -> equal(left, right, expression) ? 0 : 1;

            default -> throw runtimeError(
                    expression,
                    "operador binário desconhecido: %s",
                    expression.op()
            );
        };
    }

    private Object add(Object left, Object right, BinaryOp at) {
        if (left instanceof String a && right instanceof String b) {
            return a + b;
        }

        return arithmetic(left, right, at, '+');
    }

    private Object arithmetic(
            Object left,
            Object right,
            Node at,
            char operator
    ) {
        if (left instanceof Integer a && right instanceof Integer b) {
            try {
                return switch (operator) {
                    case '+' -> Math.addExact(a, b);

                    case '-' -> Math.subtractExact(a, b);

                    case '*' -> Math.multiplyExact(a, b);

                    case '/' -> {
                        if (b == 0) {
                            throw runtimeError(at, "divisão por zero");
                        }

                        if (a == Integer.MIN_VALUE && b == -1) {
                            throw runtimeError(
                                    at,
                                    "estouro na operação com int"
                            );
                        }

                        yield a / b;
                    }

                    case '%' -> {
                        if (b == 0) {
                            throw runtimeError(at, "divisão por zero");
                        }

                        yield a % b;
                    }

                    default -> throw runtimeError(
                            at,
                            "operação aritmética desconhecida"
                    );
                };

            } catch (ArithmeticException e) {
                throw runtimeError(
                        at,
                        "estouro na operação com int"
                );
            }
        }

        double a = asDouble(left, at);
        double b = asDouble(right, at);

        if ((operator == '/' || operator == '%') && b == 0.0) {
            throw runtimeError(at, "divisão por zero");
        }

        double result = switch (operator) {
            case '+' -> a + b;

            case '-' -> a - b;

            case '*' -> a * b;

            case '/' -> a / b;

            case '%' -> a % b;

            default -> throw runtimeError(
                    at,
                    "operação aritmética desconhecida"
            );
        };

        return checkedDouble(result, at);
    }

    private int compare(Object left, Object right, Node at) {
        if (left instanceof Number a && right instanceof Number b) {
            double leftNumber = a.doubleValue();
            double rightNumber = b.doubleValue();

            return leftNumber < rightNumber
                    ? -1
                    : leftNumber > rightNumber ? 1 : 0;
        }

        throw runtimeError(
                at,
                "comparação exige operandos numéricos"
        );
    }

    private boolean equal(Object left, Object right, Node at) {
        if (left instanceof Number a && right instanceof Number b) {
            return a.doubleValue() == b.doubleValue();
        }

        if (left instanceof String a && right instanceof String b) {
            return a.equals(b);
        }

        throw runtimeError(
                at,
                "igualdade exige operandos do mesmo tipo"
        );
    }

    private Object evaluateCall(CallExpr call) {
        if (!call.name().equals("health") || call.args().size() != 1) {
            throw runtimeError(
                    call,
                    "chamada nativa inválida: %s",
                    call.name()
            );
        }

        String name = asString(
                evaluate(call.args().get(0)),
                call.args().get(0)
        );

        return character(name, call).hp;
    }

    // =========================================================
    // VARIÁVEIS E TIPOS
    // =========================================================

    private Object variable(VarRef reference) {
        for (Map<String, Variable> scope : scopes) {
            Variable variable = scope.get(reference.name());

            if (variable != null) {
                return variable.value();
            }
        }

        throw runtimeError(
                reference,
                "variável '%s' não declarada",
                reference.name()
        );
    }

    private CharacterState character(String name, Node at) {
        CharacterState character = characters.get(name);

        if (character == null) {
            throw runtimeError(
                    at,
                    "personagem '%s' não existe",
                    name
            );
        }

        return character;
    }

    private Object convertForType(Type type, Object value, Node at) {
        if (type == Type.FLOAT && value instanceof Integer integer) {
            return integer.doubleValue();
        }

        if ((type == Type.INT && value instanceof Integer)
                || (type == Type.FLOAT && value instanceof Double)
                || (type == Type.STRING && value instanceof String)) {
            return value;
        }

        throw runtimeError(
                at,
                "valor incompatível com o tipo %s",
                type
        );
    }

    private int asInt(Object value, Node at) {
        if (value instanceof Integer integer) {
            return integer;
        }

        throw runtimeError(
                at,
                "era esperado um valor int"
        );
    }

    private double asDouble(Object value, Node at) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }

        throw runtimeError(
                at,
                "era esperado um valor numérico"
        );
    }

    private String asString(Object value, Node at) {
        if (value instanceof String string) {
            return string;
        }

        throw runtimeError(
                at,
                "era esperado um valor string"
        );
    }

    private double checkedDouble(double value, Node at) {
        if (!Double.isFinite(value)) {
            throw runtimeError(
                    at,
                    "resultado float não finito"
            );
        }

        return value;
    }

    // =========================================================
    // ESCOPO E RESULTADO
    // =========================================================

    private void inScope(Runnable action) {
        scopes.push(new LinkedHashMap<>());

        try {
            action.run();
        } finally {
            scopes.pop();
        }
    }

    private ExecutionResult result() {
        Map<String, CharacterSnapshot> snapshots = new LinkedHashMap<>();

        characters.forEach((name, character) ->
                snapshots.put(
                        name,
                        new CharacterSnapshot(
                                character.hp,
                                character.maxHp,
                                name.equals(playerName)
                        )
                )
        );

        return new ExecutionResult(
                gameOver ? Status.GAME_OVER : Status.COMPLETED,
                playerName,
                Collections.unmodifiableMap(snapshots),
                victory
        );
    }

    private CompileError runtimeError(
            Node at,
            String format,
            Object... args
    ) {
        return new CompileError(
                "Execução",
                at.line(),
                at.col(),
                String.format(format, args)
        );
    }
}

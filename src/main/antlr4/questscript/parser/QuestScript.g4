grammar QuestScript;

program : statement* EOF ;

statement
    : declaration
    | assignment
    | command
    | whileStmt
    | ifStmt
    | block
    ;

block : '{' statement* '}' ;

declaration : type ID '=' expr ';' ;
assignment  : ID '=' expr ';' ;

type : 'int' | 'float' | 'string' ;

// Comandos nativos do domínio
command
    : 'personagem' '(' expr ',' expr ')' ';'                  # PersonagemCmd
    | 'atacar' '(' expr ',' expr ',' expr ',' expr ')' ';'    # AtacarCmd
    | 'curar' '(' expr ',' expr ')' ';'                       # CurarCmd
    | 'log_batalha' '(' expr ',' expr ')' ';'                 # LogCmd
    ;

whileStmt : 'while' '(' expr ')' statement ;
ifStmt    : 'if' '(' expr ')' statement ('else' statement)? ;

// Precedência: no ANTLR4, quanto mais acima, MAIOR a precedência
expr
    : '-' expr                                # NegExpr
    | '!' expr                                # NotExpr
    | expr op=('*' | '/' | '%') expr          # MulDivExpr
    | expr op=('+' | '-') expr                # AddSubExpr
    | expr op=('<' | '<=' | '>' | '>=') expr  # RelExpr
    | expr op=('==' | '!=') expr              # EqExpr
    | expr op='&&' expr                       # AndExpr
    | expr op='||' expr                       # OrExpr
    | '(' expr ')'                            # ParenExpr
    | ID '(' (expr (',' expr)*)? ')'          # CallExpr
    | FLOAT                                   # FloatLit
    | INT                                     # IntLit
    | STRING                                  # StringLit
    | ID                                      # VarRef
    ;

// Léxico
FLOAT  : [0-9]+ '.' [0-9]+ ;
INT    : [0-9]+ ;
STRING : '"' ( ~["\\\r\n] | '\\' . )* '"' ;
ID     : [a-zA-Z_][a-zA-Z_0-9]* ;

LINE_COMMENT : '//' ~[\r\n]* -> skip ;
WS           : [ \t\r\n]+ -> skip ;

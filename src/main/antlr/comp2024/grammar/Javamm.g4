grammar Javamm;

@header {
    package pt.up.fe.comp2024;
}

DOT : '.' ;
EQUALS : '=';
COMMA : ',' ;
SEMI : ';' ;
LCURLY : '{' ;
RCURLY : '}' ;
LPAREN : '(' ;
RPAREN : ')' ;
LBRACK : '[' ;
RBRACK : ']' ;
NEG : '!' ;
MUL : '*' ;
DIV : '/' ;
ADD : '+' ;
SUB : '-' ;
LESSER : '<' ;
AND : '&&' ;

IMPORT : 'import' ;
CLASS : 'class' ;
EXTENDS : 'extends' ;
INT : 'int' ;
BOOLEAN : 'boolean' ;
PUBLIC : 'public' ;
RETURN : 'return' ;
NEW : 'new' ;
IF : 'if' ;
ELSE : 'else' ;
WHILE : 'while' ;
STATIC : 'static' ;
VOID : 'void' ;
TRUE : 'true' ;
FALSE : 'false' ;

INTEGER : ([1-9][0-9]*) | [0];
ID : [a-zA-Z_$][a-zA-Z_0-9$]* ;

WS : [ \t\n\r\f]+ -> skip ;
ANY_CHAR_EXCEPT_NEWLINE: ~[\r\n] ;
COMMENT : '//' ~[\r\n]* -> skip;
MULTI_LINE_COMMENT: '/*' .*? '*/' -> skip;

program : (importDecl)* classDecl EOF;  // DONE?

importDecl : IMPORT value+=ID  (DOT value+=ID)* SEMI #Import;  // DONE?

classDecl locals[boolean hasParent=false]// DONE?
    : CLASS name=ID
        (EXTENDS parent=ID {$hasParent=true;})?
        LCURLY
        (varDecl)*
        (methodDecl)*
        RCURLY
    ;

varDecl // DONE?
    : type name=ID SEMI
    ;

type //DONE?
    : name= INT varArgs='...'
    | name= INT intArray=LBRACK RBRACK
    | name= INT
    | name= BOOLEAN
    | name= ID
    ;

methodDecl locals[boolean isPublic=false, boolean isMain=false]
    : (PUBLIC {$isPublic=true;})?
        type name=ID
        LPAREN (param (COMMA param)*)? RPAREN
        LCURLY varDecl* stmt* RCURLY
    | (PUBLIC {$isPublic=true;})?
        STATIC VOID name='main' {$isMain=true;} LPAREN ID LBRACK RBRACK ID RPAREN
        LCURLY varDecl* stmt* RCURLY
    ;

param // DONE?
    : type name=ID
    ;

stmt // DONE?
    : expr EQUALS expr SEMI #AssignStmt //
    | LCURLY ( stmt )* RCURLY #BracketsCode
    | IF LPAREN expr RPAREN stmt (ELSE stmt)? #Conditional
    | WHILE LPAREN expr RPAREN stmt #Loop
    | expr SEMI #Expression
    | RETURN expr SEMI #ReturnStmt
    ;

expr
    : LPAREN expr RPAREN #Parenthesis //
    | expr DOT name=ID LPAREN (expr (COMMA expr)*)? RPAREN #MethodCallExpr //
    | op= NEG expr #Negation //
    | expr op= (MUL | DIV) expr #BinaryExpr //
    | expr op= (ADD | SUB) expr #BinaryExpr //
    | expr op= LESSER expr #BinaryExpr //
    | expr op= AND expr #BinaryExpr //
    | expr LBRACK expr RBRACK #ArrayAccess //
    | expr DOT 'length' #ArrayLength //
    | NEW INT LBRACK expr RBRACK #ArrayCreation //
    | NEW name=ID LPAREN RPAREN #ClassInsta
    | LBRACK (expr (COMMA expr)*)? RBRACK #ArrayInsta
    | value= (TRUE | FALSE) #BoolLiteral
    | value=INTEGER #IntegerLiteral //
    | 'this' #This
    | name=ID #VarRefExpr //
    ;




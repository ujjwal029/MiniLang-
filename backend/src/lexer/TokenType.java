package lexer;

public enum TokenType {
    // Original keywords & literals
    LET,
    IDENTIFIER,
    NUMBER,
    PLUS,
    MINUS,
    STAR,
    SLASH,
    EQUAL,
    SEMICOLON,
    LEFT_PAREN,
    RIGHT_PAREN,
    PRINT,
    EOF,

    // New Data Types & Keywords
    INT,
    FLOAT,
    STRING,
    BOOL,
    CONST,
    IF,
    ELSE,
    FOR,
    WHILE,
    SWITCH,
    CASE,
    FUNCTION,
    RETURN,
    TRUE,
    FALSE,

    // New Literal Types
    FLOAT_LIT,
    STRING_LIT,

    // New Comparison Operators
    EQUAL_EQUAL,  // ==
    NOT_EQUAL,    // !=
    GREATER,      // >
    LESS,         // <
    GREATER_EQUAL,// >=
    LESS_EQUAL,   // <=

    // New Logical Operators
    AND,          // &&
    OR,           // ||
    NOT,          // !

    // New Punctuation / Brackets
    LEFT_BRACE,   // {
    RIGHT_BRACE,  // }
    LEFT_BRACKET, // [
    RIGHT_BRACKET,// ]
    COMMA,        // ,
    COLON         // :
}


package lexer;

public class Token {
    public final TokenType type;
    public final String value;
    public final int line;

    public Token(TokenType type, String value) {
        this(type, value, 1);
    }

    public Token(TokenType type, String value, int line) {
        this.type = type;
        this.value = value;
        this.line = line;
    }

    @Override
    public String toString() {
        return "Token{" + "type=" + type + ", value='" + value + '\'' + ", line=" + line + '}';
    }
}


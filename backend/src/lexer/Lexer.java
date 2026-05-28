package lexer;

import java.util.ArrayList;
import java.util.List;

public class Lexer {
    private final String source;
    private int position;
    private int line;

    public Lexer(String source) {
        this.source = source;
        this.position = 0;
        this.line = 1;
    }

    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();
        while (position < source.length()) {
            char currentChar = source.charAt(position);

            if (Character.isWhitespace(currentChar)) {
                if (currentChar == '\n') {
                    line++;
                }
                position++;
                continue;
            }

            // Single line and Multi-line comments
            if (currentChar == '/' && position + 1 < source.length() && source.charAt(position + 1) == '/') {
                while (position < source.length() && source.charAt(position) != '\n') {
                    position++;
                }
                continue;
            }

            if (currentChar == '/' && position + 1 < source.length() && source.charAt(position + 1) == '*') {
                position += 2;
                while (position < source.length()) {
                    if (source.charAt(position) == '*' && position + 1 < source.length() && source.charAt(position + 1) == '/') {
                        position += 2;
                        break;
                    }
                    if (source.charAt(position) == '\n') {
                        line++;
                    }
                    position++;
                }
                continue;
            }

            if (Character.isLetter(currentChar) || currentChar == '_') {
                tokens.add(tokenizeIdentifierOrKeyword());
                continue;
            }

            if (Character.isDigit(currentChar)) {
                tokens.add(tokenizeNumber());
                continue;
            }

            if (currentChar == '"') {
                tokens.add(tokenizeString());
                continue;
            }

            // Operators & Punctuation
            switch (currentChar) {
                case '+':
                    tokens.add(new Token(TokenType.PLUS, "+", line));
                    position++;
                    break;
                case '-':
                    tokens.add(new Token(TokenType.MINUS, "-", line));
                    position++;
                    break;
                case '*':
                    tokens.add(new Token(TokenType.STAR, "*", line));
                    position++;
                    break;
                case '/':
                    tokens.add(new Token(TokenType.SLASH, "/", line));
                    position++;
                    break;
                case ';':
                    tokens.add(new Token(TokenType.SEMICOLON, ";", line));
                    position++;
                    break;
                case '(':
                    tokens.add(new Token(TokenType.LEFT_PAREN, "(", line));
                    position++;
                    break;
                case ')':
                    tokens.add(new Token(TokenType.RIGHT_PAREN, ")", line));
                    position++;
                    break;
                case '{':
                    tokens.add(new Token(TokenType.LEFT_BRACE, "{", line));
                    position++;
                    break;
                case '}':
                    tokens.add(new Token(TokenType.RIGHT_BRACE, "}", line));
                    position++;
                    break;
                case '[':
                    tokens.add(new Token(TokenType.LEFT_BRACKET, "[", line));
                    position++;
                    break;
                case ']':
                    tokens.add(new Token(TokenType.RIGHT_BRACKET, "]", line));
                    position++;
                    break;
                case ',':
                    tokens.add(new Token(TokenType.COMMA, ",", line));
                    position++;
                    break;
                case ':':
                    tokens.add(new Token(TokenType.COLON, ":", line));
                    position++;
                    break;
                case '=':
                    if (position + 1 < source.length() && source.charAt(position + 1) == '=') {
                        tokens.add(new Token(TokenType.EQUAL_EQUAL, "==", line));
                        position += 2;
                    } else {
                        tokens.add(new Token(TokenType.EQUAL, "=", line));
                        position++;
                    }
                    break;
                case '!':
                    if (position + 1 < source.length() && source.charAt(position + 1) == '=') {
                        tokens.add(new Token(TokenType.NOT_EQUAL, "!=", line));
                        position += 2;
                    } else {
                        tokens.add(new Token(TokenType.NOT, "!", line));
                        position++;
                    }
                    break;
                case '>':
                    if (position + 1 < source.length() && source.charAt(position + 1) == '=') {
                        tokens.add(new Token(TokenType.GREATER_EQUAL, ">=", line));
                        position += 2;
                    } else {
                        tokens.add(new Token(TokenType.GREATER, ">", line));
                        position++;
                    }
                    break;
                case '<':
                    if (position + 1 < source.length() && source.charAt(position + 1) == '=') {
                        tokens.add(new Token(TokenType.LESS_EQUAL, "<=", line));
                        position += 2;
                    } else {
                        tokens.add(new Token(TokenType.LESS, "<", line));
                        position++;
                    }
                    break;
                case '&':
                    if (position + 1 < source.length() && source.charAt(position + 1) == '&') {
                        tokens.add(new Token(TokenType.AND, "&&", line));
                        position += 2;
                    } else {
                        throw new RuntimeException("Lexer error: unexpected character '&' at line " + line + ", expected '&&'");
                    }
                    break;
                case '|':
                    if (position + 1 < source.length() && source.charAt(position + 1) == '|') {
                        tokens.add(new Token(TokenType.OR, "||", line));
                        position += 2;
                    } else {
                        throw new RuntimeException("Lexer error: unexpected character '|' at line " + line + ", expected '||'");
                    }
                    break;
                default:
                    throw new RuntimeException("Lexer error: unexpected character '" + currentChar + "' at line " + line);
            }
        }
        tokens.add(new Token(TokenType.EOF, "", line));
        return tokens;
    }

    private Token tokenizeIdentifierOrKeyword() {
        StringBuilder sb = new StringBuilder();
        while (position < source.length() && (Character.isLetterOrDigit(source.charAt(position)) || source.charAt(position) == '_')) {
            sb.append(source.charAt(position));
            position++;
        }
        String value = sb.toString();
        switch (value) {
            case "let": return new Token(TokenType.LET, value, line);
            case "print": return new Token(TokenType.PRINT, value, line);
            case "int": return new Token(TokenType.INT, value, line);
            case "float": return new Token(TokenType.FLOAT, value, line);
            case "string": return new Token(TokenType.STRING, value, line);
            case "bool": return new Token(TokenType.BOOL, value, line);
            case "const": return new Token(TokenType.CONST, value, line);
            case "if": return new Token(TokenType.IF, value, line);
            case "else": return new Token(TokenType.ELSE, value, line);
            case "for": return new Token(TokenType.FOR, value, line);
            case "while": return new Token(TokenType.WHILE, value, line);
            case "switch": return new Token(TokenType.SWITCH, value, line);
            case "case": return new Token(TokenType.CASE, value, line);
            case "function": return new Token(TokenType.FUNCTION, value, line);
            case "return": return new Token(TokenType.RETURN, value, line);
            case "true": return new Token(TokenType.TRUE, value, line);
            case "false": return new Token(TokenType.FALSE, value, line);
            default: return new Token(TokenType.IDENTIFIER, value, line);
        }
    }

    private Token tokenizeNumber() {
        StringBuilder sb = new StringBuilder();
        while (position < source.length() && Character.isDigit(source.charAt(position))) {
            sb.append(source.charAt(position));
            position++;
        }
        if (position < source.length() && source.charAt(position) == '.' && position + 1 < source.length() && Character.isDigit(source.charAt(position + 1))) {
            sb.append('.');
            position++; // consume '.'
            while (position < source.length() && Character.isDigit(source.charAt(position))) {
                sb.append(source.charAt(position));
                position++;
            }
            return new Token(TokenType.FLOAT_LIT, sb.toString(), line);
        }
        return new Token(TokenType.NUMBER, sb.toString(), line);
    }

    private Token tokenizeString() {
        StringBuilder sb = new StringBuilder();
        position++; // consume '"'
        int startLine = line;
        while (position < source.length() && source.charAt(position) != '"') {
            char currentChar = source.charAt(position);
            if (currentChar == '\n') {
                line++;
            }
            sb.append(currentChar);
            position++;
        }
        if (position >= source.length()) {
            throw new RuntimeException("Lexer error: Unterminated string literal starting at line " + startLine);
        }
        position++; // consume '"'
        return new Token(TokenType.STRING_LIT, sb.toString(), startLine);
    }
}


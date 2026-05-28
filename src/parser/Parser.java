
package parser;

import ast.*;
import lexer.Token;
import lexer.TokenType;

import java.util.ArrayList;
import java.util.List;

public class Parser {
    private final List<Token> tokens;
    private int position;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.position = 0;
    }

    public List<Statement> parseProgram() {
        List<Statement> statements = new ArrayList<>();
        while (!isAtEnd()) {
            statements.add(parseStatement());
        }
        return statements;
    }

    private Statement parseStatement() {
        if (match(TokenType.LET)) {
            return parseLetStatement();
        } else if (match(TokenType.PRINT)) {
            return parsePrintStatement();
        } else if (check(TokenType.IDENTIFIER)) {
            return parseAssignmentStatement();
        } else {
            throw new RuntimeException("Syntax error: Unexpected token " + peek());
        }
    }

    private Statement parseLetStatement() {
        Token nameToken = consume(TokenType.IDENTIFIER, "Expect variable name after 'let'.");
        consume(TokenType.EQUAL, "Expect '=' after variable name.");
        Expression expr = parseExpression();
        consume(TokenType.SEMICOLON, "Expect ';' after variable declaration.");
        return new LetStatement(nameToken.value, expr);
    }

    private Statement parsePrintStatement() {
        consume(TokenType.LEFT_PAREN, "Expect '(' after 'print'.");
        Expression expr = parseExpression();
        consume(TokenType.RIGHT_PAREN, "Expect ')' after expression.");
        consume(TokenType.SEMICOLON, "Expect ';' after print statement.");
        return new PrintStatement(expr);
    }

    private Statement parseAssignmentStatement() {
        Token nameToken = consume(TokenType.IDENTIFIER, "Expect variable name.");
        consume(TokenType.EQUAL, "Expect '=' after variable name.");
        Expression expr = parseExpression();
        consume(TokenType.SEMICOLON, "Expect ';' after assignment.");
        return new AssignmentStatement(nameToken.value, expr);
    }

    private Expression parseExpression() {
        return parseTerm();
    }

    private Expression parseTerm() {
        Expression expr = parseFactor();

        while (match(TokenType.PLUS) || match(TokenType.MINUS)) {
            Token operatorToken = previous();
            BinaryExpression.TokenOperator op = BinaryExpression.TokenOperator.fromTokenType(operatorToken.type);
            Expression right = parseFactor();
            expr = new BinaryExpression(expr, op, right);
        }

        return expr;
    }

    private Expression parseFactor() {
        Expression expr = parsePrimary();

        while (match(TokenType.STAR) || match(TokenType.SLASH)) {
            Token operatorToken = previous();
            BinaryExpression.TokenOperator op = BinaryExpression.TokenOperator.fromTokenType(operatorToken.type);
            Expression right = parsePrimary();
            expr = new BinaryExpression(expr, op, right);
        }

        return expr;
    }

    private Expression parsePrimary() {
        if (match(TokenType.NUMBER)) {
            return new NumberExpression(Integer.parseInt(previous().value));
        }

        if (match(TokenType.IDENTIFIER)) {
            return new VariableExpression(previous().value);
        }

        if (match(TokenType.LEFT_PAREN)) {
            Expression expr = parseExpression();
            consume(TokenType.RIGHT_PAREN, "Expect ')' after expression.");
            return expr;
        }

        throw new RuntimeException("Syntax error: Expect expression. Found: " + peek());
    }

    // Helper methods
    private boolean check(TokenType type) {
        if (isAtEnd()) return false;
        return peek().type == type;
    }

    private boolean match(TokenType type) {
        if (check(type)) {
            advance();
            return true;
        }
        return false;
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) return advance();
        throw new RuntimeException(message + " Found: " + peek());
    }

    private Token advance() {
        if (!isAtEnd()) position++;
        return previous();
    }

    private Token peek() {
        return tokens.get(position);
    }

    private Token previous() {
        return tokens.get(position - 1);
    }

    private boolean isAtEnd() {
        return peek().type == TokenType.EOF;
    }
}

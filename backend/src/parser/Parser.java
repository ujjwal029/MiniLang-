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
        if (match(TokenType.LEFT_BRACE)) {
            int startLine = previous().line;
            BlockStatement stmt = new BlockStatement(parseBlock());
            stmt.line = startLine;
            return stmt;
        } else if (match(TokenType.LET)) {
            return parseVarDecl("let", false, previous().line);
        } else if (match(TokenType.CONST)) {
            return parseVarDecl("const", true, previous().line);
        } else if (match(TokenType.INT)) {
            return parseVarDecl("int", false, previous().line);
        } else if (match(TokenType.FLOAT)) {
            return parseVarDecl("float", false, previous().line);
        } else if (match(TokenType.STRING)) {
            return parseVarDecl("string", false, previous().line);
        } else if (match(TokenType.BOOL)) {
            return parseVarDecl("bool", false, previous().line);
        } else if (match(TokenType.IF)) {
            return parseIfStatement(previous().line);
        } else if (match(TokenType.WHILE)) {
            return parseWhileStatement(previous().line);
        } else if (match(TokenType.FOR)) {
            return parseForStatement(previous().line);
        } else if (match(TokenType.SWITCH)) {
            return parseSwitchStatement(previous().line);
        } else if (match(TokenType.FUNCTION)) {
            return parseFunctionDecl(previous().line);
        } else if (match(TokenType.RETURN)) {
            return parseReturnStatement(previous().line);
        } else if (match(TokenType.PRINT)) {
            return parsePrintStatement(previous().line);
        } else {
            return parseExpressionStatement();
        }
    }

    private List<Statement> parseBlock() {
        List<Statement> statements = new ArrayList<>();
        while (!check(TokenType.RIGHT_BRACE) && !isAtEnd()) {
            statements.add(parseStatement());
        }
        consume(TokenType.RIGHT_BRACE, "Expect '}' after block.");
        return statements;
    }

    private Statement parseVarDecl(String type, boolean isConst, int startLine) {
        Token nameToken = consume(TokenType.IDENTIFIER, "Expect variable name after declaration.");
        Expression initExpr = null;
        if (match(TokenType.EQUAL)) {
            initExpr = parseExpression();
        }
        consume(TokenType.SEMICOLON, "Expect ';' after variable declaration.");
        VarDeclStatement stmt = new VarDeclStatement(type, nameToken.value, initExpr, isConst);
        stmt.line = startLine;
        return stmt;
    }

    private Statement parseIfStatement(int startLine) {
        consume(TokenType.LEFT_PAREN, "Expect '(' after 'if'.");
        Expression condition = parseExpression();
        consume(TokenType.RIGHT_PAREN, "Expect ')' after condition.");
        Statement thenBranch = parseStatement();
        Statement elseBranch = null;
        if (match(TokenType.ELSE)) {
            elseBranch = parseStatement();
        }
        IfStatement stmt = new IfStatement(condition, thenBranch, elseBranch);
        stmt.line = startLine;
        return stmt;
    }

    private Statement parseWhileStatement(int startLine) {
        consume(TokenType.LEFT_PAREN, "Expect '(' after 'while'.");
        Expression condition = parseExpression();
        consume(TokenType.RIGHT_PAREN, "Expect ')' after condition.");
        Statement body = parseStatement();
        WhileStatement stmt = new WhileStatement(condition, body);
        stmt.line = startLine;
        return stmt;
    }

    private Statement parseForStatement(int startLine) {
        consume(TokenType.LEFT_PAREN, "Expect '(' after 'for'.");
        Statement init = null;
        if (!match(TokenType.SEMICOLON)) {
            if (match(TokenType.LET)) {
                init = parseVarDecl("let", false, previous().line);
            } else if (match(TokenType.INT)) {
                init = parseVarDecl("int", false, previous().line);
            } else if (match(TokenType.FLOAT)) {
                init = parseVarDecl("float", false, previous().line);
            } else if (match(TokenType.STRING)) {
                init = parseVarDecl("string", false, previous().line);
            } else if (match(TokenType.BOOL)) {
                init = parseVarDecl("bool", false, previous().line);
            } else {
                Expression lhs = parseExpression();
                consume(TokenType.SEMICOLON, "Expect ';' after initializer expression.");
                init = new ExpressionStatement(lhs);
                ((ExpressionStatement) init).line = previous().line;
            }
        }
        Expression condition = null;
        if (!check(TokenType.SEMICOLON)) {
            condition = parseExpression();
        }
        consume(TokenType.SEMICOLON, "Expect ';' after loop condition.");
        Statement update = null;
        if (!check(TokenType.RIGHT_PAREN)) {
            Expression expr = parseExpression();
            update = new ExpressionStatement(expr);
            ((ExpressionStatement) update).line = previous().line;
        }
        consume(TokenType.RIGHT_PAREN, "Expect ')' after for clauses.");
        Statement body = parseStatement();
        ForStatement stmt = new ForStatement(init, condition, update, body);
        stmt.line = startLine;
        return stmt;
    }

    private Statement parseSwitchStatement(int startLine) {
        consume(TokenType.LEFT_PAREN, "Expect '(' after 'switch'.");
        Expression expression = parseExpression();
        consume(TokenType.RIGHT_PAREN, "Expect ')' after switch expression.");
        consume(TokenType.LEFT_BRACE, "Expect '{' before switch body.");
        List<SwitchCase> cases = new ArrayList<>();
        while (!check(TokenType.RIGHT_BRACE) && !isAtEnd()) {
            consume(TokenType.CASE, "Expect 'case' inside switch.");
            Expression caseVal = parseExpression();
            consume(TokenType.COLON, "Expect ':' after case value.");
            List<Statement> body = new ArrayList<>();
            while (!check(TokenType.CASE) && !check(TokenType.RIGHT_BRACE) && !isAtEnd()) {
                body.add(parseStatement());
            }
            cases.add(new SwitchCase(caseVal, body));
        }
        consume(TokenType.RIGHT_BRACE, "Expect '}' after switch body.");
        SwitchStatement stmt = new SwitchStatement(expression, cases);
        stmt.line = startLine;
        return stmt;
    }

    private Statement parseFunctionDecl(int startLine) {
        Token nameToken = consume(TokenType.IDENTIFIER, "Expect function name.");
        consume(TokenType.LEFT_PAREN, "Expect '(' after function name.");
        List<FunctionDeclStatement.Parameter> parameters = new ArrayList<>();
        if (!check(TokenType.RIGHT_PAREN)) {
            do {
                String type = "any";
                if (check(TokenType.INT) || check(TokenType.FLOAT) || check(TokenType.STRING) || check(TokenType.BOOL)) {
                    type = advance().value;
                }
                Token paramName = consume(TokenType.IDENTIFIER, "Expect parameter name.");
                parameters.add(new FunctionDeclStatement.Parameter(type, paramName.value));
            } while (match(TokenType.COMMA));
        }
        consume(TokenType.RIGHT_PAREN, "Expect ')' after parameters.");
        consume(TokenType.LEFT_BRACE, "Expect '{' before function body.");
        int bodyStartLine = previous().line;
        BlockStatement body = new BlockStatement(parseBlock());
        body.line = bodyStartLine;
        FunctionDeclStatement stmt = new FunctionDeclStatement(nameToken.value, parameters, "any", body);
        stmt.line = startLine;
        return stmt;
    }

    private Statement parseReturnStatement(int startLine) {
        Expression expr = null;
        if (!check(TokenType.SEMICOLON)) {
            expr = parseExpression();
        }
        consume(TokenType.SEMICOLON, "Expect ';' after return statement.");
        ReturnStatement stmt = new ReturnStatement(expr);
        stmt.line = startLine;
        return stmt;
    }

    private Statement parsePrintStatement(int startLine) {
        consume(TokenType.LEFT_PAREN, "Expect '(' after 'print'.");
        Expression expr = parseExpression();
        consume(TokenType.RIGHT_PAREN, "Expect ')' after expression.");
        consume(TokenType.SEMICOLON, "Expect ';' after print statement.");
        PrintStatement stmt = new PrintStatement(expr);
        stmt.line = startLine;
        return stmt;
    }

    private Statement parseExpressionStatement() {
        Expression expr = parseExpression();
        int startLine = peek().line;
        consume(TokenType.SEMICOLON, "Expect ';' after expression statement.");
        ExpressionStatement stmt = new ExpressionStatement(expr);
        stmt.line = startLine;
        return stmt;
    }

    private Expression parseExpression() {
        return parseAssignment();
    }

    private Expression parseAssignment() {
        Expression expr = parseOr();

        if (match(TokenType.EQUAL)) {
            Token equals = previous();
            Expression value = parseAssignment();

            if (expr instanceof VariableExpression) {
                String name = ((VariableExpression) expr).name;
                AssignmentStatement stmt = new AssignmentStatement(name, value);
                stmt.line = equals.line;
                return stmt;
            } else if (expr instanceof ArrayAccessExpression) {
                ArrayAccessExpression arrAccess = (ArrayAccessExpression) expr;
                ArrayAssignmentExpression stmt = new ArrayAssignmentExpression(arrAccess.arrayName, arrAccess.index, value);
                stmt.line = equals.line;
                return stmt;
            }
            throw new RuntimeException("Line " + equals.line + ": Invalid assignment target.");
        }

        return expr;
    }

    private Expression parseOr() {
        Expression expr = parseAnd();
        while (match(TokenType.OR)) {
            Token op = previous();
            Expression right = parseAnd();
            expr = new LogicalExpression(expr, "||", right);
        }
        return expr;
    }

    private Expression parseAnd() {
        Expression expr = parseEquality();
        while (match(TokenType.AND)) {
            Token op = previous();
            Expression right = parseEquality();
            expr = new LogicalExpression(expr, "&&", right);
        }
        return expr;
    }

    private Expression parseEquality() {
        Expression expr = parseComparison();
        while (match(TokenType.EQUAL_EQUAL) || match(TokenType.NOT_EQUAL)) {
            Token operatorToken = previous();
            BinaryExpression.TokenOperator op = BinaryExpression.TokenOperator.fromTokenType(operatorToken.type);
            Expression right = parseComparison();
            expr = new BinaryExpression(expr, op, right);
        }
        return expr;
    }

    private Expression parseComparison() {
        Expression expr = parseTerm();
        while (match(TokenType.GREATER) || match(TokenType.GREATER_EQUAL) ||
               match(TokenType.LESS) || match(TokenType.LESS_EQUAL)) {
            Token operatorToken = previous();
            BinaryExpression.TokenOperator op = BinaryExpression.TokenOperator.fromTokenType(operatorToken.type);
            Expression right = parseTerm();
            expr = new BinaryExpression(expr, op, right);
        }
        return expr;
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
        Expression expr = parseCallOrAccess();
        while (match(TokenType.STAR) || match(TokenType.SLASH)) {
            Token operatorToken = previous();
            BinaryExpression.TokenOperator op = BinaryExpression.TokenOperator.fromTokenType(operatorToken.type);
            Expression right = parseCallOrAccess();
            expr = new BinaryExpression(expr, op, right);
        }
        return expr;
    }

    private Expression parseCallOrAccess() {
        Expression expr = parseUnary();

        while (true) {
            if (match(TokenType.LEFT_PAREN)) {
                expr = finishFunctionCall(expr);
            } else if (match(TokenType.LEFT_BRACKET)) {
                expr = finishArrayAccess(expr);
            } else {
                break;
            }
        }

        return expr;
    }

    private Expression finishFunctionCall(Expression callee) {
        if (!(callee instanceof VariableExpression)) {
            throw new RuntimeException("Line " + peek().line + ": Can only call identifiers as functions.");
        }
        String name = ((VariableExpression) callee).name;
        List<Expression> arguments = new ArrayList<>();
        if (!check(TokenType.RIGHT_PAREN)) {
            do {
                arguments.add(parseExpression());
            } while (match(TokenType.COMMA));
        }
        consume(TokenType.RIGHT_PAREN, "Expect ')' after function arguments.");
        return new FunctionCallExpression(name, arguments);
    }

    private Expression finishArrayAccess(Expression array) {
        if (!(array instanceof VariableExpression)) {
            throw new RuntimeException("Line " + peek().line + ": Can only access array elements of an identifier.");
        }
        String name = ((VariableExpression) array).name;
        Expression index = parseExpression();
        consume(TokenType.RIGHT_BRACKET, "Expect ']' after array index.");
        return new ArrayAccessExpression(name, index);
    }

    private Expression parseUnary() {
        if (match(TokenType.NOT) || match(TokenType.MINUS)) {
            Token op = previous();
            Expression right = parseUnary();
            return new UnaryExpression(op.value, right);
        }
        return parsePrimary();
    }

    private Expression parsePrimary() {
        if (match(TokenType.NUMBER)) {
            return new NumberExpression(Integer.parseInt(previous().value));
        }
        if (match(TokenType.FLOAT_LIT)) {
            return new FloatLiteralExpression(Double.parseDouble(previous().value));
        }
        if (match(TokenType.STRING_LIT)) {
            return new StringLiteralExpression(previous().value);
        }
        if (match(TokenType.TRUE)) {
            return new BooleanLiteralExpression(true);
        }
        if (match(TokenType.FALSE)) {
            return new BooleanLiteralExpression(false);
        }
        if (match(TokenType.IDENTIFIER)) {
            return new VariableExpression(previous().value);
        }
        if (match(TokenType.LEFT_PAREN)) {
            Expression expr = parseExpression();
            consume(TokenType.RIGHT_PAREN, "Expect ')' after expression.");
            return expr;
        }
        if (match(TokenType.LEFT_BRACKET)) {
            List<Expression> elements = new ArrayList<>();
            if (!check(TokenType.RIGHT_BRACKET)) {
                do {
                    elements.add(parseExpression());
                } while (match(TokenType.COMMA));
            }
            consume(TokenType.RIGHT_BRACKET, "Expect ']' after array literal.");
            return new ArrayLiteralExpression(elements);
        }

        throw new RuntimeException("Line " + peek().line + ": Syntax error: Expect expression. Found: '" + peek().value + "'");
    }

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
        throw new RuntimeException("Line " + peek().line + ": " + message + " Found: '" + peek().value + "'");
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



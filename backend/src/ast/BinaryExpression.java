package ast;

import lexer.TokenType;

public class BinaryExpression implements Expression {
    public final Expression left;
    public final TokenOperator operator;
    public final Expression right;

    public enum TokenOperator {
        PLUS, MINUS, STAR, SLASH,
        EQUAL_EQUAL, NOT_EQUAL, GREATER, LESS, GREATER_EQUAL, LESS_EQUAL;

        public static TokenOperator fromTokenType(TokenType type) {
            switch (type) {
                case PLUS: return PLUS;
                case MINUS: return MINUS;
                case STAR: return STAR;
                case SLASH: return SLASH;
                case EQUAL_EQUAL: return EQUAL_EQUAL;
                case NOT_EQUAL: return NOT_EQUAL;
                case GREATER: return GREATER;
                case LESS: return LESS;
                case GREATER_EQUAL: return GREATER_EQUAL;
                case LESS_EQUAL: return LESS_EQUAL;
                default: throw new IllegalArgumentException("Unknown binary operator type: " + type);
            }
        }
    }


    public BinaryExpression(Expression left, TokenOperator operator, Expression right) {
        this.left = left;
        this.operator = operator;
        this.right = right;
    }
}

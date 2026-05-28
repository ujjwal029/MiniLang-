package ast;

public class LogicalExpression implements Expression {
    public final Expression left;
    public final String operator;
    public final Expression right;

    public LogicalExpression(Expression left, String operator, Expression right) {
        this.left = left;
        this.operator = operator;
        this.right = right;
    }
}

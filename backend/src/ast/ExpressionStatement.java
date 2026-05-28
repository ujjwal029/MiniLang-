package ast;

public class ExpressionStatement implements Statement {
    public final Expression expression;
    public int line = 1;

    public ExpressionStatement(Expression expression) {
        this.expression = expression;
    }
}

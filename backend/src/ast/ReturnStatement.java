package ast;

public class ReturnStatement implements Statement {
    public final Expression expression;
    public int line = 1;

    public ReturnStatement(Expression expression) {
        this.expression = expression;
    }
}

package ast;

public class PrintStatement implements Statement {
    public final Expression expression;
    public int line = 1;

    public PrintStatement(Expression expression) {
        this.expression = expression;
    }
}


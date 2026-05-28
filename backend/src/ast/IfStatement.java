package ast;

public class IfStatement implements Statement {
    public final Expression condition;
    public final Statement thenStatement;
    public final Statement elseStatement;
    public int line = 1;

    public IfStatement(Expression condition, Statement thenStatement, Statement elseStatement) {
        this.condition = condition;
        this.thenStatement = thenStatement;
        this.elseStatement = elseStatement;
    }
}

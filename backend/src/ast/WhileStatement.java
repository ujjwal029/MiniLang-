package ast;

public class WhileStatement implements Statement {
    public final Expression condition;
    public final Statement body;
    public int line = 1;

    public WhileStatement(Expression condition, Statement body) {
        this.condition = condition;
        this.body = body;
    }
}

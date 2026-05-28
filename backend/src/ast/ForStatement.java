package ast;

public class ForStatement implements Statement {
    public final Statement init;
    public final Expression condition;
    public final Statement update;
    public final Statement body;
    public int line = 1;

    public ForStatement(Statement init, Expression condition, Statement update, Statement body) {
        this.init = init;
        this.condition = condition;
        this.update = update;
        this.body = body;
    }
}

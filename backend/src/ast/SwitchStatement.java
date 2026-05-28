package ast;

import java.util.List;

public class SwitchStatement implements Statement {
    public final Expression expression;
    public final List<SwitchCase> cases;
    public int line = 1;

    public SwitchStatement(Expression expression, List<SwitchCase> cases) {
        this.expression = expression;
        this.cases = cases;
    }
}

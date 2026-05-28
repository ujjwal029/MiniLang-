package ast;

import java.util.List;

public class SwitchCase {
    public final Expression value; // null for 'default' if we add it, but requirement is 'case 1:'
    public final List<Statement> body;

    public SwitchCase(Expression value, List<Statement> body) {
        this.value = value;
        this.body = body;
    }
}

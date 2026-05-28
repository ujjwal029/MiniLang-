package ast;

import java.util.List;

public class BlockStatement implements Statement {
    public final List<Statement> statements;
    public int line = 1;

    public BlockStatement(List<Statement> statements) {
        this.statements = statements;
    }
}

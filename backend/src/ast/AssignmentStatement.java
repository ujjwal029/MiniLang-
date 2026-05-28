package ast;

public class AssignmentStatement implements Statement, Expression {
    public final String variableName;
    public final Expression expression;
    public int line = 1;

    public AssignmentStatement(String variableName, Expression expression) {
        this.variableName = variableName;
        this.expression = expression;
    }
}



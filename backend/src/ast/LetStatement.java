package ast;

public class LetStatement implements Statement {
    public final String variableName;
    public final Expression expression;

    public LetStatement(String variableName, Expression expression) {
        this.variableName = variableName;
        this.expression = expression;
    }
}

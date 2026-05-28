package ast;

public class VarDeclStatement implements Statement {
    public final String type;       // "int", "float", "string", "bool", or "let"
    public final String variableName;
    public final Expression expression;
    public final boolean isConst;
    public int line = 1;

    public VarDeclStatement(String type, String variableName, Expression expression, boolean isConst) {
        this.type = type;
        this.variableName = variableName;
        this.expression = expression;
        this.isConst = isConst;
    }
}

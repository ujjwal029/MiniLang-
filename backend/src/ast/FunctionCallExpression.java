package ast;

import java.util.List;

public class FunctionCallExpression implements Expression {
    public final String functionName;
    public final List<Expression> arguments;

    public FunctionCallExpression(String functionName, List<Expression> arguments) {
        this.functionName = functionName;
        this.arguments = arguments;
    }
}

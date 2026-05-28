package ast;

import java.util.List;

public class FunctionDeclStatement implements Statement {
    public final String functionName;
    public final List<Parameter> parameters;
    public final String returnType;
    public final BlockStatement body;
    public int line = 1;

    public static class Parameter {
        public final String type;
        public final String name;

        public Parameter(String type, String name) {
            this.type = type;
            this.name = name;
        }
    }

    public FunctionDeclStatement(String functionName, List<Parameter> parameters, String returnType, BlockStatement body) {
        this.functionName = functionName;
        this.parameters = parameters;
        this.returnType = returnType;
        this.body = body;
    }
}

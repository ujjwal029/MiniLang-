package semantic;

public class Symbol {
    public final String name;
    public final String type; // "int", "float", "string", "bool", "array", "function", "any", "let"
    public final boolean isConst;
    public final int line;

    public Symbol(String name, String type, boolean isConst, int line) {
        this.name = name;
        this.type = type;
        this.isConst = isConst;
        this.line = line;
    }
}

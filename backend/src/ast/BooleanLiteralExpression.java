package ast;

public class BooleanLiteralExpression implements Expression {
    public final boolean value;

    public BooleanLiteralExpression(boolean value) {
        this.value = value;
    }
}

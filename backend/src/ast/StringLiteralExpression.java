package ast;

public class StringLiteralExpression implements Expression {
    public final String value;

    public StringLiteralExpression(String value) {
        this.value = value;
    }
}

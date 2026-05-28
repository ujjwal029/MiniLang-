package ast;

public class FloatLiteralExpression implements Expression {
    public final double value;

    public FloatLiteralExpression(double value) {
        this.value = value;
    }
}

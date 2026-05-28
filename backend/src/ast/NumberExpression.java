package ast;

public class NumberExpression implements Expression {
    public final int value;

    public NumberExpression(int value) {
        this.value = value;
    }
}

package ast;

public class ArrayAccessExpression implements Expression {
    public final String arrayName;
    public final Expression index;

    public ArrayAccessExpression(String arrayName, Expression index) {
        this.arrayName = arrayName;
        this.index = index;
    }
}

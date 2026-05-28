package ast;

public class ArrayAssignmentExpression implements Expression, Statement {
    public final String arrayName;
    public final Expression index;
    public final Expression value;
    public int line = 1;

    public ArrayAssignmentExpression(String arrayName, Expression index, Expression value) {
        this.arrayName = arrayName;
        this.index = index;
        this.value = value;
    }
}

package ast;

import java.util.List;

public class ArrayLiteralExpression implements Expression {
    public final List<Expression> elements;

    public ArrayLiteralExpression(List<Expression> elements) {
        this.elements = elements;
    }
}

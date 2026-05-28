package interpreter;

import ast.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Interpreter {
    private Environment environment = new Environment(null);
    private final List<DebugStep> debugSteps = new ArrayList<>();
    private final StringBuilder stdoutAccumulator = new StringBuilder();

    public static class ReturnException extends RuntimeException {
        public final Object value;
        public ReturnException(Object value) {
            this.value = value;
        }
    }

    public static class FunctionValue {
        public final FunctionDeclStatement declaration;
        public final Environment closure;

        public FunctionValue(FunctionDeclStatement declaration, Environment closure) {
            this.declaration = declaration;
            this.closure = closure;
        }

        @Override
        public String toString() {
            return "<function " + declaration.functionName + ">";
        }
    }

    public static class DebugStep {
        public final int line;
        public final String statement;
        public final Map<String, String> memory;
        public final String output;

        public DebugStep(int line, String statement, Map<String, String> memory, String output) {
            this.line = line;
            this.statement = statement;
            this.memory = memory;
            this.output = output;
        }
    }

    public static class Environment {
        private final Environment parent;
        private final Map<String, Object> values = new HashMap<>();

        public Environment(Environment parent) {
            this.parent = parent;
        }

        public void define(String name, Object value) {
            values.put(name, value);
        }

        public void assign(String name, Object value) {
            if (values.containsKey(name)) {
                values.put(name, value);
                return;
            }
            if (parent != null) {
                parent.assign(name, value);
                return;
            }
            throw new RuntimeException("Runtime Error: Undefined variable '" + name + "'.");
        }

        public Object get(String name) {
            if (values.containsKey(name)) {
                return values.get(name);
            }
            if (parent != null) {
                return parent.get(name);
            }
            throw new RuntimeException("Runtime Error: Undefined variable '" + name + "'.");
        }

        public boolean containsKey(String name) {
            if (values.containsKey(name)) return true;
            if (parent != null) return parent.containsKey(name);
            return false;
        }

        public Map<String, Object> getFlattenedValues() {
            Map<String, Object> flat = new HashMap<>();
            if (parent != null) {
                flat.putAll(parent.getFlattenedValues());
            }
            flat.putAll(values);
            return flat;
        }
    }

    public void interpret(List<Statement> statements) {
        for (Statement stmt : statements) {
            execute(stmt);
        }
    }

    private void execute(Statement stmt) {
        if (stmt == null) return;

        // Log the active step for debugging (before executing the statement effects)
        logStep(stmt);

        if (stmt instanceof BlockStatement) {
            BlockStatement block = (BlockStatement) stmt;
            Environment previous = this.environment;
            this.environment = new Environment(previous);
            try {
                for (Statement subStmt : block.statements) {
                    execute(subStmt);
                }
            } finally {
                this.environment = previous;
            }
        } else if (stmt instanceof VarDeclStatement) {
            VarDeclStatement varDecl = (VarDeclStatement) stmt;
            Object value = null;
            if (varDecl.expression != null) {
                value = evaluate(varDecl.expression);
            }
            environment.define(varDecl.variableName, value);
        } else if (stmt instanceof LetStatement) {
            LetStatement let = (LetStatement) stmt;
            Object value = evaluate(let.expression);
            environment.define(let.variableName, value);
        } else if (stmt instanceof AssignmentStatement) {
            AssignmentStatement assign = (AssignmentStatement) stmt;
            Object value = evaluate(assign.expression);
            environment.assign(assign.variableName, value);
        } else if (stmt instanceof ArrayAssignmentExpression) {
            ArrayAssignmentExpression arrAssign = (ArrayAssignmentExpression) stmt;
            Object arrObj = environment.get(arrAssign.arrayName);
            if (!(arrObj instanceof List)) {
                throw new RuntimeException("Runtime Error: '" + arrAssign.arrayName + "' is not an array.");
            }
            List<Object> list = (List<Object>) arrObj;
            Object idxObj = evaluate(arrAssign.index);
            if (!(idxObj instanceof Integer)) {
                throw new RuntimeException("Runtime Error: Array index must be an integer.");
            }
            int idx = (Integer) idxObj;
            Object val = evaluate(arrAssign.value);
            if (idx < 0 || idx > list.size()) {
                throw new RuntimeException("Runtime Error: Array index out of bounds: " + idx + ", size: " + list.size());
            }
            if (idx == list.size()) {
                list.add(val); // Insertion / Push support!
            } else {
                list.set(idx, val); // Re-assignment support!
            }
        } else if (stmt instanceof PrintStatement) {
            PrintStatement printStmt = (PrintStatement) stmt;
            Object value = evaluate(printStmt.expression);
            String outputStr = stringify(value);
            stdoutAccumulator.append(outputStr).append("\n");
            System.out.println(outputStr);
        } else if (stmt instanceof IfStatement) {
            IfStatement ifStmt = (IfStatement) stmt;
            Object condition = evaluate(ifStmt.condition);
            if (isTruthy(condition)) {
                execute(ifStmt.thenStatement);
            } else if (ifStmt.elseStatement != null) {
                execute(ifStmt.elseStatement);
            }
        } else if (stmt instanceof WhileStatement) {
            WhileStatement whileStmt = (WhileStatement) stmt;
            while (isTruthy(evaluate(whileStmt.condition))) {
                execute(whileStmt.body);
            }
        } else if (stmt instanceof ForStatement) {
            ForStatement forStmt = (ForStatement) stmt;
            Environment previous = this.environment;
            this.environment = new Environment(previous);
            try {
                if (forStmt.init != null) {
                    execute(forStmt.init);
                }
                while (forStmt.condition == null || isTruthy(evaluate(forStmt.condition))) {
                    execute(forStmt.body);
                    if (forStmt.update != null) {
                        execute(forStmt.update);
                    }
                }
            } finally {
                this.environment = previous;
            }
        } else if (stmt instanceof SwitchStatement) {
            SwitchStatement sw = (SwitchStatement) stmt;
            Object swValue = evaluate(sw.expression);
            boolean matched = false;
            for (SwitchCase sc : sw.cases) {
                Object caseValue = evaluate(sc.value);
                if (swValue.equals(caseValue)) {
                    matched = true;
                    for (Statement scStmt : sc.body) {
                        execute(scStmt);
                    }
                    break;
                }
            }
        } else if (stmt instanceof FunctionDeclStatement) {
            FunctionDeclStatement func = (FunctionDeclStatement) stmt;
            FunctionValue funcVal = new FunctionValue(func, this.environment);
            environment.define(func.functionName, funcVal);
        } else if (stmt instanceof ReturnStatement) {
            ReturnStatement ret = (ReturnStatement) stmt;
            Object value = null;
            if (ret.expression != null) {
                value = evaluate(ret.expression);
            }
            throw new ReturnException(value);
        } else if (stmt instanceof ExpressionStatement) {
            evaluate(((ExpressionStatement) stmt).expression);
        } else {
            throw new RuntimeException("Interpreter error: Unknown statement type.");
        }
    }

    private Object evaluate(Expression expr) {
        if (expr instanceof NumberExpression) {
            return ((NumberExpression) expr).value;
        } else if (expr instanceof FloatLiteralExpression) {
            return ((FloatLiteralExpression) expr).value;
        } else if (expr instanceof StringLiteralExpression) {
            return ((StringLiteralExpression) expr).value;
        } else if (expr instanceof BooleanLiteralExpression) {
            return ((BooleanLiteralExpression) expr).value;
        } else if (expr instanceof VariableExpression) {
            String name = ((VariableExpression) expr).name;
            return environment.get(name);
        } else if (expr instanceof BinaryExpression) {
            BinaryExpression binExpr = (BinaryExpression) expr;
            Object left = evaluate(binExpr.left);
            Object right = evaluate(binExpr.right);

            switch (binExpr.operator) {
                case PLUS:
                    if (left instanceof String || right instanceof String) {
                        return stringify(left) + stringify(right);
                    }
                    if (left instanceof Double || right instanceof Double) {
                        return doubleValue(left) + doubleValue(right);
                    }
                    return intValue(left) + intValue(right);
                case MINUS:
                    if (left instanceof Double || right instanceof Double) {
                        return doubleValue(left) - doubleValue(right);
                    }
                    return intValue(left) - intValue(right);
                case STAR:
                    if (left instanceof Double || right instanceof Double) {
                        return doubleValue(left) * doubleValue(right);
                    }
                    return intValue(left) * intValue(right);
                case SLASH:
                    if (left instanceof Double || right instanceof Double) {
                        double divisor = doubleValue(right);
                        if (divisor == 0.0) throw new RuntimeException("Runtime Error: Division by zero.");
                        return doubleValue(left) / divisor;
                    }
                    int divisor = intValue(right);
                    if (divisor == 0) throw new RuntimeException("Runtime Error: Division by zero.");
                    return intValue(left) / divisor;
                case EQUAL_EQUAL:
                    return left.equals(right);
                case NOT_EQUAL:
                    return !left.equals(right);
                case GREATER:
                    return doubleValue(left) > doubleValue(right);
                case LESS:
                    return doubleValue(left) < doubleValue(right);
                case GREATER_EQUAL:
                    return doubleValue(left) >= doubleValue(right);
                case LESS_EQUAL:
                    return doubleValue(left) <= doubleValue(right);
                default:
                    throw new RuntimeException("Runtime Error: Unknown operator.");
            }
        } else if (expr instanceof UnaryExpression) {
            UnaryExpression un = (UnaryExpression) expr;
            Object right = evaluate(un.right);
            if (un.operator.equals("!")) {
                return !isTruthy(right);
            } else if (un.operator.equals("-")) {
                if (right instanceof Double) {
                    return -(Double) right;
                }
                return -(Integer) right;
            }
            throw new RuntimeException("Runtime Error: Unknown unary operator: " + un.operator);
        } else if (expr instanceof LogicalExpression) {
            LogicalExpression log = (LogicalExpression) expr;
            Object left = evaluate(log.left);
            if (log.operator.equals("||")) {
                if (isTruthy(left)) return left;
            } else {
                if (!isTruthy(left)) return left;
            }
            return evaluate(log.right);
        } else if (expr instanceof ArrayLiteralExpression) {
            ArrayLiteralExpression arr = (ArrayLiteralExpression) expr;
            List<Object> elements = new ArrayList<>();
            for (Expression el : arr.elements) {
                elements.add(evaluate(el));
            }
            return elements;
        } else if (expr instanceof ArrayAccessExpression) {
            ArrayAccessExpression access = (ArrayAccessExpression) expr;
            Object arrObj = environment.get(access.arrayName);
            if (!(arrObj instanceof List)) {
                throw new RuntimeException("Runtime Error: '" + access.arrayName + "' is not an array.");
            }
            List<Object> list = (List<Object>) arrObj;
            Object idxObj = evaluate(access.index);
            if (!(idxObj instanceof Integer)) {
                throw new RuntimeException("Runtime Error: Array index must be an integer.");
            }
            int idx = (Integer) idxObj;
            if (idx < 0 || idx >= list.size()) {
                throw new RuntimeException("Runtime Error: Array index out of bounds: " + idx + ", size: " + list.size());
            }
            return list.get(idx);
        } else if (expr instanceof FunctionCallExpression) {
            FunctionCallExpression call = (FunctionCallExpression) expr;
            Object funcObj = environment.get(call.functionName);
            if (!(funcObj instanceof FunctionValue)) {
                throw new RuntimeException("Runtime Error: '" + call.functionName + "' is not a function.");
            }
            FunctionValue func = (FunctionValue) funcObj;
            if (call.arguments.size() != func.declaration.parameters.size()) {
                throw new RuntimeException("Runtime Error: Function expects " + func.declaration.parameters.size() + " arguments, got " + call.arguments.size());
            }

            Environment callEnv = new Environment(func.closure);
            for (int i = 0; i < func.declaration.parameters.size(); i++) {
                callEnv.define(func.declaration.parameters.get(i).name, evaluate(call.arguments.get(i)));
            }

            Environment previous = this.environment;
            this.environment = callEnv;
            Object result = null;
            try {
                execute(func.declaration.body);
            } catch (ReturnException re) {
                result = re.value;
            } finally {
                this.environment = previous;
            }
            return result;
        } else if (expr instanceof AssignmentStatement) {
            AssignmentStatement assign = (AssignmentStatement) expr;
            Object value = evaluate(assign.expression);
            environment.assign(assign.variableName, value);
            return value;
        } else if (expr instanceof ArrayAssignmentExpression) {
            ArrayAssignmentExpression arrAssign = (ArrayAssignmentExpression) expr;
            Object arrObj = environment.get(arrAssign.arrayName);
            if (!(arrObj instanceof List)) {
                throw new RuntimeException("Runtime Error: '" + arrAssign.arrayName + "' is not an array.");
            }
            List<Object> list = (List<Object>) arrObj;
            Object idxObj = evaluate(arrAssign.index);
            if (!(idxObj instanceof Integer)) {
                throw new RuntimeException("Runtime Error: Array index must be an integer.");
            }
            int idx = (Integer) idxObj;
            Object val = evaluate(arrAssign.value);
            if (idx < 0 || idx > list.size()) {
                throw new RuntimeException("Runtime Error: Array index out of bounds: " + idx + ", size: " + list.size());
            }
            if (idx == list.size()) {
                list.add(val);
            } else {
                list.set(idx, val);
            }
            return val;
        }
        throw new RuntimeException("Interpreter error: Unknown expression type.");
    }

    private void logStep(Statement stmt) {
        int statementLine = 1;
        String statementText = "statement";

        if (stmt instanceof VarDeclStatement) {
            VarDeclStatement s = (VarDeclStatement) stmt;
            statementLine = s.line;
            statementText = (s.isConst ? "const " : s.type + " ") + s.variableName + (s.expression != null ? " = ..." : "");
        } else if (stmt instanceof AssignmentStatement) {
            AssignmentStatement s = (AssignmentStatement) stmt;
            statementLine = s.line;
            statementText = s.variableName + " = ...";
        } else if (stmt instanceof PrintStatement) {
            PrintStatement s = (PrintStatement) stmt;
            statementLine = s.line;
            statementText = "print(...)";
        } else if (stmt instanceof IfStatement) {
            IfStatement s = (IfStatement) stmt;
            statementLine = s.line;
            statementText = "if (...)";
        } else if (stmt instanceof WhileStatement) {
            WhileStatement s = (WhileStatement) stmt;
            statementLine = s.line;
            statementText = "while (...)";
        } else if (stmt instanceof ForStatement) {
            ForStatement s = (ForStatement) stmt;
            statementLine = s.line;
            statementText = "for (...)";
        } else if (stmt instanceof SwitchStatement) {
            SwitchStatement s = (SwitchStatement) stmt;
            statementLine = s.line;
            statementText = "switch (...)";
        } else if (stmt instanceof FunctionDeclStatement) {
            FunctionDeclStatement s = (FunctionDeclStatement) stmt;
            statementLine = s.line;
            statementText = "function " + s.functionName + "(...)";
        } else if (stmt instanceof ReturnStatement) {
            ReturnStatement s = (ReturnStatement) stmt;
            statementLine = s.line;
            statementText = "return ...";
        } else if (stmt instanceof ExpressionStatement) {
            ExpressionStatement s = (ExpressionStatement) stmt;
            statementLine = s.line;
            statementText = "expr;";
        } else if (stmt instanceof BlockStatement) {
            BlockStatement s = (BlockStatement) stmt;
            statementLine = s.line;
            statementText = "{ ... }";
        }

        // Only log concrete execution steps that represent lines of code (skip raw block statements to avoid visual jumpiness)
        if (stmt instanceof BlockStatement) return;

        Map<String, Object> rawMem = environment.getFlattenedValues();
        Map<String, String> memSnapshot = new HashMap<>();
        for (Map.Entry<String, Object> entry : rawMem.entrySet()) {
            memSnapshot.put(entry.getKey(), stringify(entry.getValue()));
        }

        debugSteps.add(new DebugStep(statementLine, statementText, memSnapshot, stdoutAccumulator.toString()));
    }

    private boolean isTruthy(Object obj) {
        if (obj == null) return false;
        if (obj instanceof Boolean) return (Boolean) obj;
        return true;
    }

    private double doubleValue(Object obj) {
        if (obj instanceof Number) return ((Number) obj).doubleValue();
        throw new RuntimeException("Runtime Error: Expected number value.");
    }

    private int intValue(Object obj) {
        if (obj instanceof Number) return ((Number) obj).intValue();
        throw new RuntimeException("Runtime Error: Expected integer value.");
    }

    private String stringify(Object obj) {
        if (obj == null) return "null";
        if (obj instanceof List) {
            List<Object> list = (List<Object>) obj;
            StringBuilder sb = new StringBuilder();
            sb.append("[");
            for (int i = 0; i < list.size(); i++) {
                sb.append(stringify(list.get(i)));
                if (i < list.size() - 1) sb.append(", ");
            }
            sb.append("]");
            return sb.toString();
        }
        return obj.toString();
    }

    public List<DebugStep> getDebugSteps() {
        return debugSteps;
    }
}


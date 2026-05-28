package codegen;

import ast.*;
import java.util.ArrayList;
import java.util.List;

public class ICGenerator {
    private final List<String> instructions = new ArrayList<>();
    private int tempCount = 0;
    private int labelCount = 0;

    private String newTemp() {
        return "t" + (tempCount++);
    }

    private String newLabel() {
        return "L" + (labelCount++);
    }

    public List<String> generate(List<Statement> statements) {
        for (Statement stmt : statements) {
            generateStatement(stmt);
        }
        return instructions;
    }

    private void generateStatement(Statement stmt) {
        if (stmt instanceof BlockStatement) {
            for (Statement subStmt : ((BlockStatement) stmt).statements) {
                generateStatement(subStmt);
            }
        } else if (stmt instanceof VarDeclStatement) {
            VarDeclStatement varDecl = (VarDeclStatement) stmt;
            if (varDecl.expression != null) {
                String val = generateExpression(varDecl.expression);
                instructions.add(varDecl.variableName + " = " + val);
            } else {
                instructions.add(varDecl.variableName + " = null");
            }
        } else if (stmt instanceof LetStatement) {
            LetStatement let = (LetStatement) stmt;
            String val = generateExpression(let.expression);
            instructions.add(let.variableName + " = " + val);
        } else if (stmt instanceof AssignmentStatement) {
            AssignmentStatement assign = (AssignmentStatement) stmt;
            String val = generateExpression(assign.expression);
            instructions.add(assign.variableName + " = " + val);
        } else if (stmt instanceof ArrayAssignmentExpression) {
            ArrayAssignmentExpression arrAssign = (ArrayAssignmentExpression) stmt;
            String idx = generateExpression(arrAssign.index);
            String val = generateExpression(arrAssign.value);
            instructions.add(arrAssign.arrayName + "[" + idx + "] = " + val);
        } else if (stmt instanceof PrintStatement) {
            PrintStatement printStmt = (PrintStatement) stmt;
            String val = generateExpression(printStmt.expression);
            instructions.add("param " + val);
            instructions.add("call print, 1");
        } else if (stmt instanceof IfStatement) {
            IfStatement ifStmt = (IfStatement) stmt;
            String cond = generateExpression(ifStmt.condition);
            String elseLabel = newLabel();
            String endLabel = newLabel();
            instructions.add("ifFalse " + cond + " goto " + elseLabel);
            generateStatement(ifStmt.thenStatement);
            instructions.add("goto " + endLabel);
            instructions.add("label " + elseLabel);
            if (ifStmt.elseStatement != null) {
                generateStatement(ifStmt.elseStatement);
            }
            instructions.add("label " + endLabel);
        } else if (stmt instanceof WhileStatement) {
            WhileStatement whileStmt = (WhileStatement) stmt;
            String startLabel = newLabel();
            String endLabel = newLabel();
            instructions.add("label " + startLabel);
            String cond = generateExpression(whileStmt.condition);
            instructions.add("ifFalse " + cond + " goto " + endLabel);
            generateStatement(whileStmt.body);
            instructions.add("goto " + startLabel);
            instructions.add("label " + endLabel);
        } else if (stmt instanceof ForStatement) {
            ForStatement forStmt = (ForStatement) stmt;
            String startLabel = newLabel();
            String endLabel = newLabel();
            if (forStmt.init != null) {
                generateStatement(forStmt.init);
            }
            instructions.add("label " + startLabel);
            if (forStmt.condition != null) {
                String cond = generateExpression(forStmt.condition);
                instructions.add("ifFalse " + cond + " goto " + endLabel);
            }
            generateStatement(forStmt.body);
            if (forStmt.update != null) {
                generateStatement(forStmt.update);
            }
            instructions.add("goto " + startLabel);
            instructions.add("label " + endLabel);
        } else if (stmt instanceof SwitchStatement) {
            SwitchStatement sw = (SwitchStatement) stmt;
            String exprVal = generateExpression(sw.expression);
            String endLabel = newLabel();
            for (SwitchCase sc : sw.cases) {
                String caseVal = generateExpression(sc.value);
                String matchLabel = newLabel();
                String nextLabel = newLabel();
                String cond = newTemp();
                instructions.add(cond + " = " + exprVal + " == " + caseVal);
                instructions.add("ifFalse " + cond + " goto " + nextLabel);
                instructions.add("label " + matchLabel);
                for (Statement subStmt : sc.body) {
                    generateStatement(subStmt);
                }
                instructions.add("goto " + endLabel);
                instructions.add("label " + nextLabel);
            }
            instructions.add("label " + endLabel);
        } else if (stmt instanceof FunctionDeclStatement) {
            FunctionDeclStatement func = (FunctionDeclStatement) stmt;
            instructions.add("label " + func.functionName);
            for (FunctionDeclStatement.Parameter p : func.parameters) {
                instructions.add("param " + p.name);
            }
            generateStatement(func.body);
            instructions.add("return");
        } else if (stmt instanceof ReturnStatement) {
            ReturnStatement ret = (ReturnStatement) stmt;
            if (ret.expression != null) {
                String val = generateExpression(ret.expression);
                instructions.add("return " + val);
            } else {
                instructions.add("return");
            }
        } else if (stmt instanceof ExpressionStatement) {
            generateExpression(((ExpressionStatement) stmt).expression);
        }
    }

    private String generateExpression(Expression expr) {
        if (expr instanceof NumberExpression) {
            return String.valueOf(((NumberExpression) expr).value);
        } else if (expr instanceof FloatLiteralExpression) {
            return String.valueOf(((FloatLiteralExpression) expr).value);
        } else if (expr instanceof StringLiteralExpression) {
            return "\"" + ((StringLiteralExpression) expr).value + "\"";
        } else if (expr instanceof BooleanLiteralExpression) {
            return String.valueOf(((BooleanLiteralExpression) expr).value);
        } else if (expr instanceof VariableExpression) {
            return ((VariableExpression) expr).name;
        } else if (expr instanceof BinaryExpression) {
            BinaryExpression bin = (BinaryExpression) expr;
            String left = generateExpression(bin.left);
            String right = generateExpression(bin.right);
            String temp = newTemp();
            String op = getOpString(bin.operator);
            instructions.add(temp + " = " + left + " " + op + " " + right);
            return temp;
        } else if (expr instanceof UnaryExpression) {
            UnaryExpression un = (UnaryExpression) expr;
            String right = generateExpression(un.right);
            String temp = newTemp();
            instructions.add(temp + " = " + un.operator + right);
            return temp;
        } else if (expr instanceof LogicalExpression) {
            LogicalExpression log = (LogicalExpression) expr;
            String left = generateExpression(log.left);
            String right = generateExpression(log.right);
            String temp = newTemp();
            instructions.add(temp + " = " + left + " " + log.operator + " " + right);
            return temp;
        } else if (expr instanceof ArrayLiteralExpression) {
            ArrayLiteralExpression arr = (ArrayLiteralExpression) expr;
            String temp = newTemp();
            instructions.add(temp + " = new Array(" + arr.elements.size() + ")");
            for (int i = 0; i < arr.elements.size(); i++) {
                String val = generateExpression(arr.elements.get(i));
                instructions.add(temp + "[" + i + "] = " + val);
            }
            return temp;
        } else if (expr instanceof ArrayAccessExpression) {
            ArrayAccessExpression access = (ArrayAccessExpression) expr;
            String idx = generateExpression(access.index);
            String temp = newTemp();
            instructions.add(temp + " = " + access.arrayName + "[" + idx + "]");
            return temp;
        } else if (expr instanceof FunctionCallExpression) {
            FunctionCallExpression call = (FunctionCallExpression) expr;
            for (Expression arg : call.arguments) {
                String val = generateExpression(arg);
                instructions.add("param " + val);
            }
            String temp = newTemp();
            instructions.add(temp + " = call " + call.functionName + ", " + call.arguments.size());
            return temp;
        } else if (expr instanceof AssignmentStatement) {
            AssignmentStatement assign = (AssignmentStatement) expr;
            String val = generateExpression(assign.expression);
            instructions.add(assign.variableName + " = " + val);
            return assign.variableName;
        } else if (expr instanceof ArrayAssignmentExpression) {
            ArrayAssignmentExpression arrAssign = (ArrayAssignmentExpression) expr;
            String idx = generateExpression(arrAssign.index);
            String val = generateExpression(arrAssign.value);
            instructions.add(arrAssign.arrayName + "[" + idx + "] = " + val);
            return arrAssign.arrayName + "[" + idx + "]";
        }
        return "null";
    }

    private String getOpString(BinaryExpression.TokenOperator op) {
        switch (op) {
            case PLUS: return "+";
            case MINUS: return "-";
            case STAR: return "*";
            case SLASH: return "/";
            case EQUAL_EQUAL: return "==";
            case NOT_EQUAL: return "!=";
            case GREATER: return ">";
            case LESS: return "<";
            case GREATER_EQUAL: return ">=";
            case LESS_EQUAL: return "<=";
            default: return "";
        }
    }
}

package optimizer;

import ast.*;
import java.util.ArrayList;
import java.util.List;

public class Optimizer {

    public List<Statement> optimize(List<Statement> statements) {
        List<Statement> optimized = new ArrayList<>();
        for (Statement stmt : statements) {
            Statement opt = optimizeStatement(stmt);
            if (opt != null) {
                optimized.add(opt);
            }
        }
        return optimized;
    }

    private Statement optimizeStatement(Statement stmt) {
        if (stmt instanceof BlockStatement) {
            List<Statement> subStmts = new ArrayList<>();
            for (Statement sub : ((BlockStatement) stmt).statements) {
                Statement optSub = optimizeStatement(sub);
                if (optSub != null) {
                    subStmts.add(optSub);
                }
            }
            return new BlockStatement(subStmts);
        } else if (stmt instanceof VarDeclStatement) {
            VarDeclStatement varDecl = (VarDeclStatement) stmt;
            Expression optExpr = varDecl.expression != null ? optimizeExpression(varDecl.expression) : null;
            return new VarDeclStatement(varDecl.type, varDecl.variableName, optExpr, varDecl.isConst);
        } else if (stmt instanceof LetStatement) {
            LetStatement let = (LetStatement) stmt;
            Expression optExpr = optimizeExpression(let.expression);
            return new LetStatement(let.variableName, optExpr);
        } else if (stmt instanceof AssignmentStatement) {
            AssignmentStatement assign = (AssignmentStatement) stmt;
            Expression optExpr = optimizeExpression(assign.expression);
            return new AssignmentStatement(assign.variableName, optExpr);
        } else if (stmt instanceof ArrayAssignmentExpression) {
            ArrayAssignmentExpression arrAssign = (ArrayAssignmentExpression) stmt;
            Expression optIdx = optimizeExpression(arrAssign.index);
            Expression optVal = optimizeExpression(arrAssign.value);
            return new ArrayAssignmentExpression(arrAssign.arrayName, optIdx, optVal);
        } else if (stmt instanceof PrintStatement) {
            PrintStatement printStmt = (PrintStatement) stmt;
            Expression optExpr = optimizeExpression(printStmt.expression);
            return new PrintStatement(optExpr);
        } else if (stmt instanceof IfStatement) {
            IfStatement ifStmt = (IfStatement) stmt;
            Expression optCond = optimizeExpression(ifStmt.condition);

            if (optCond instanceof BooleanLiteralExpression) {
                boolean val = ((BooleanLiteralExpression) optCond).value;
                if (val) {
                    return optimizeStatement(ifStmt.thenStatement);
                } else {
                    return ifStmt.elseStatement != null ? optimizeStatement(ifStmt.elseStatement) : null;
                }
            }
            Statement optThen = optimizeStatement(ifStmt.thenStatement);
            Statement optElse = ifStmt.elseStatement != null ? optimizeStatement(ifStmt.elseStatement) : null;
            return new IfStatement(optCond, optThen, optElse);
        } else if (stmt instanceof WhileStatement) {
            WhileStatement whileStmt = (WhileStatement) stmt;
            Expression optCond = optimizeExpression(whileStmt.condition);

            if (optCond instanceof BooleanLiteralExpression) {
                boolean val = ((BooleanLiteralExpression) optCond).value;
                if (!val) {
                    return null;
                }
            }
            Statement optBody = optimizeStatement(whileStmt.body);
            return new WhileStatement(optCond, optBody);
        } else if (stmt instanceof ForStatement) {
            ForStatement forStmt = (ForStatement) stmt;
            Statement optInit = forStmt.init != null ? optimizeStatement(forStmt.init) : null;
            Expression optCond = forStmt.condition != null ? optimizeExpression(forStmt.condition) : null;
            Statement optUpdate = forStmt.update != null ? optimizeStatement(forStmt.update) : null;

            if (optCond instanceof BooleanLiteralExpression) {
                boolean val = ((BooleanLiteralExpression) optCond).value;
                if (!val) {
                    return optInit;
                }
            }
            Statement optBody = optimizeStatement(forStmt.body);
            return new ForStatement(optInit, optCond, optUpdate, optBody);
        } else if (stmt instanceof SwitchStatement) {
            SwitchStatement sw = (SwitchStatement) stmt;
            Expression optExpr = optimizeExpression(sw.expression);
            List<SwitchCase> cases = new ArrayList<>();
            for (SwitchCase sc : sw.cases) {
                Expression optCaseVal = optimizeExpression(sc.value);
                List<Statement> body = new ArrayList<>();
                for (Statement sub : sc.body) {
                    Statement optSub = optimizeStatement(sub);
                    if (optSub != null) {
                        body.add(optSub);
                    }
                }
                cases.add(new SwitchCase(optCaseVal, body));
            }
            return new SwitchStatement(optExpr, cases);
        } else if (stmt instanceof FunctionDeclStatement) {
            FunctionDeclStatement func = (FunctionDeclStatement) stmt;
            BlockStatement optBody = (BlockStatement) optimizeStatement(func.body);
            return new FunctionDeclStatement(func.functionName, func.parameters, func.returnType, optBody);
        } else if (stmt instanceof ReturnStatement) {
            ReturnStatement ret = (ReturnStatement) stmt;
            Expression optExpr = ret.expression != null ? optimizeExpression(ret.expression) : null;
            return new ReturnStatement(optExpr);
        } else if (stmt instanceof ExpressionStatement) {
            Expression optExpr = optimizeExpression(((ExpressionStatement) stmt).expression);
            return new ExpressionStatement(optExpr);
        }
        return stmt;
    }

    private Expression optimizeExpression(Expression expr) {
        if (expr instanceof BinaryExpression) {
            BinaryExpression bin = (BinaryExpression) expr;
            Expression left = optimizeExpression(bin.left);
            Expression right = optimizeExpression(bin.right);

            if (left instanceof NumberExpression && right instanceof NumberExpression) {
                int leftVal = ((NumberExpression) left).value;
                int rightVal = ((NumberExpression) right).value;

                switch (bin.operator) {
                    case PLUS: return new NumberExpression(leftVal + rightVal);
                    case MINUS: return new NumberExpression(leftVal - rightVal);
                    case STAR: return new NumberExpression(leftVal * rightVal);
                    case SLASH:
                        if (rightVal != 0) return new NumberExpression(leftVal / rightVal);
                        break;
                    case EQUAL_EQUAL: return new BooleanLiteralExpression(leftVal == rightVal);
                    case NOT_EQUAL: return new BooleanLiteralExpression(leftVal != rightVal);
                    case GREATER: return new BooleanLiteralExpression(leftVal > rightVal);
                    case LESS: return new BooleanLiteralExpression(leftVal < rightVal);
                    case GREATER_EQUAL: return new BooleanLiteralExpression(leftVal >= rightVal);
                    case LESS_EQUAL: return new BooleanLiteralExpression(leftVal <= rightVal);
                }
            }

            if (left instanceof FloatLiteralExpression && right instanceof FloatLiteralExpression) {
                double leftVal = ((FloatLiteralExpression) left).value;
                double rightVal = ((FloatLiteralExpression) right).value;

                switch (bin.operator) {
                    case PLUS: return new FloatLiteralExpression(leftVal + rightVal);
                    case MINUS: return new FloatLiteralExpression(leftVal - rightVal);
                    case STAR: return new FloatLiteralExpression(leftVal * rightVal);
                    case SLASH:
                        if (rightVal != 0.0) return new FloatLiteralExpression(leftVal / rightVal);
                        break;
                    case EQUAL_EQUAL: return new BooleanLiteralExpression(leftVal == rightVal);
                    case NOT_EQUAL: return new BooleanLiteralExpression(leftVal != rightVal);
                    case GREATER: return new BooleanLiteralExpression(leftVal > rightVal);
                    case LESS: return new BooleanLiteralExpression(leftVal < rightVal);
                    case GREATER_EQUAL: return new BooleanLiteralExpression(leftVal >= rightVal);
                    case LESS_EQUAL: return new BooleanLiteralExpression(leftVal <= rightVal);
                }
            }

            if (bin.operator == BinaryExpression.TokenOperator.STAR) {
                if (right instanceof NumberExpression && ((NumberExpression) right).value == 2) {
                    return new BinaryExpression(left, BinaryExpression.TokenOperator.PLUS, left);
                }
                if (left instanceof NumberExpression && ((NumberExpression) left).value == 2) {
                    return new BinaryExpression(right, BinaryExpression.TokenOperator.PLUS, right);
                }
                if (right instanceof NumberExpression && ((NumberExpression) right).value == 1) {
                    return left;
                }
                if (left instanceof NumberExpression && ((NumberExpression) left).value == 1) {
                    return right;
                }
                if (right instanceof NumberExpression && ((NumberExpression) right).value == 0) {
                    return new NumberExpression(0);
                }
                if (left instanceof NumberExpression && ((NumberExpression) left).value == 0) {
                    return new NumberExpression(0);
                }
            }

            if (bin.operator == BinaryExpression.TokenOperator.PLUS) {
                if (right instanceof NumberExpression && ((NumberExpression) right).value == 0) {
                    return left;
                }
                if (left instanceof NumberExpression && ((NumberExpression) left).value == 0) {
                    return right;
                }
            }
            if (bin.operator == BinaryExpression.TokenOperator.MINUS) {
                if (right instanceof NumberExpression && ((NumberExpression) right).value == 0) {
                    return left;
                }
            }

            return new BinaryExpression(left, bin.operator, right);
        } else if (expr instanceof UnaryExpression) {
            UnaryExpression un = (UnaryExpression) expr;
            Expression right = optimizeExpression(un.right);

            if (un.operator.equals("!")) {
                if (right instanceof BooleanLiteralExpression) {
                    return new BooleanLiteralExpression(!((BooleanLiteralExpression) right).value);
                }
            } else if (un.operator.equals("-")) {
                if (right instanceof NumberExpression) {
                    return new NumberExpression(-((NumberExpression) right).value);
                } else if (right instanceof FloatLiteralExpression) {
                    return new FloatLiteralExpression(-((FloatLiteralExpression) right).value);
                }
            }
            return new UnaryExpression(un.operator, right);
        } else if (expr instanceof LogicalExpression) {
            LogicalExpression log = (LogicalExpression) expr;
            Expression left = optimizeExpression(log.left);
            Expression right = optimizeExpression(log.right);

            if (left instanceof BooleanLiteralExpression && right instanceof BooleanLiteralExpression) {
                boolean leftVal = ((BooleanLiteralExpression) left).value;
                boolean rightVal = ((BooleanLiteralExpression) right).value;
                if (log.operator.equals("&&")) {
                    return new BooleanLiteralExpression(leftVal && rightVal);
                } else if (log.operator.equals("||")) {
                    return new BooleanLiteralExpression(leftVal || rightVal);
                }
            }

            if (left instanceof BooleanLiteralExpression) {
                boolean val = ((BooleanLiteralExpression) left).value;
                if (log.operator.equals("&&") && !val) return new BooleanLiteralExpression(false);
                if (log.operator.equals("||") && val) return new BooleanLiteralExpression(true);
            }

            return new LogicalExpression(left, log.operator, right);
        } else if (expr instanceof ArrayLiteralExpression) {
            ArrayLiteralExpression arr = (ArrayLiteralExpression) expr;
            List<Expression> elements = new ArrayList<>();
            for (Expression el : arr.elements) {
                elements.add(optimizeExpression(el));
            }
            return new ArrayLiteralExpression(elements);
        } else if (expr instanceof ArrayAccessExpression) {
            ArrayAccessExpression access = (ArrayAccessExpression) expr;
            Expression optIdx = optimizeExpression(access.index);
            return new ArrayAccessExpression(access.arrayName, optIdx);
        } else if (expr instanceof FunctionCallExpression) {
            FunctionCallExpression call = (FunctionCallExpression) expr;
            List<Expression> args = new ArrayList<>();
            for (Expression arg : call.arguments) {
                args.add(optimizeExpression(arg));
            }
            return new FunctionCallExpression(call.functionName, args);
        }
        return expr;
    }

    public List<String> optimizeTac(List<String> tac) {
        List<String> optTac = new ArrayList<>();
        for (String ins : tac) {
            optTac.add(ins.trim());
        }
        return optTac;
    }
}

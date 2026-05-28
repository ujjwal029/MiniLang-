package semantic;

import ast.*;
import java.util.List;

public class SemanticAnalyzer {
    private SymbolTable currentScope = new SymbolTable(null);

    public void analyze(List<Statement> statements) {
        for (Statement stmt : statements) {
            analyzeStatement(stmt);
        }
    }

    private void analyzeStatement(Statement stmt) {
        if (stmt instanceof BlockStatement) {
            SymbolTable previous = currentScope;
            currentScope = new SymbolTable(previous);
            for (Statement subStmt : ((BlockStatement) stmt).statements) {
                analyzeStatement(subStmt);
            }
            currentScope = previous;
        } else if (stmt instanceof VarDeclStatement) {
            VarDeclStatement varDecl = (VarDeclStatement) stmt;
            if (currentScope.lookupLocal(varDecl.variableName)) {
                throw new RuntimeException("Semantic Error: Duplicate declaration of variable '" + varDecl.variableName + "' in this scope.");
            }
            String exprType = "any";
            if (varDecl.expression != null) {
                exprType = analyzeExpression(varDecl.expression);
                if (!varDecl.type.equals("let") && !varDecl.type.equals("const")) {
                    if (!isTypeCompatible(varDecl.type, exprType)) {
                        throw new RuntimeException("Semantic Error: Type mismatch. Cannot assign " + exprType + " to variable of type " + varDecl.type + ".");
                    }
                }
            }
            currentScope.define(new Symbol(varDecl.variableName, varDecl.type.equals("let") || varDecl.type.equals("const") ? exprType : varDecl.type, varDecl.isConst, 0));
        } else if (stmt instanceof LetStatement) {
            LetStatement let = (LetStatement) stmt;
            if (currentScope.lookupLocal(let.variableName)) {
                throw new RuntimeException("Semantic Error: Duplicate declaration of variable '" + let.variableName + "'.");
            }
            String exprType = analyzeExpression(let.expression);
            currentScope.define(new Symbol(let.variableName, exprType, false, 0));
        } else if (stmt instanceof AssignmentStatement) {
            AssignmentStatement assign = (AssignmentStatement) stmt;
            Symbol sym = currentScope.lookup(assign.variableName);
            if (sym == null) {
                throw new RuntimeException("Semantic Error: Undefined variable '" + assign.variableName + "'.");
            }
            if (sym.isConst) {
                throw new RuntimeException("Semantic Error: Cannot re-assign a value to constant '" + assign.variableName + "'.");
            }
            String exprType = analyzeExpression(assign.expression);
            if (!sym.type.equals("let") && !sym.type.equals("any")) {
                if (!isTypeCompatible(sym.type, exprType)) {
                    throw new RuntimeException("Semantic Error: Type mismatch in assignment. Cannot assign " + exprType + " to variable of type " + sym.type + ".");
                }
            }
        } else if (stmt instanceof ArrayAssignmentExpression) {
            ArrayAssignmentExpression arrAssign = (ArrayAssignmentExpression) stmt;
            Symbol sym = currentScope.lookup(arrAssign.arrayName);
            if (sym == null) {
                throw new RuntimeException("Semantic Error: Undefined array '" + arrAssign.arrayName + "'.");
            }
            String indexType = analyzeExpression(arrAssign.index);
            if (!indexType.equals("int")) {
                throw new RuntimeException("Semantic Error: Array index must be an integer. Found: " + indexType);
            }
            analyzeExpression(arrAssign.value);
        } else if (stmt instanceof PrintStatement) {
            analyzeExpression(((PrintStatement) stmt).expression);
        } else if (stmt instanceof IfStatement) {
            IfStatement ifStmt = (IfStatement) stmt;
            String condType = analyzeExpression(ifStmt.condition);
            if (!condType.equals("bool") && !condType.equals("any")) {
                throw new RuntimeException("Semantic Error: If condition must be a boolean. Found: " + condType);
            }
            analyzeStatement(ifStmt.thenStatement);
            if (ifStmt.elseStatement != null) {
                analyzeStatement(ifStmt.elseStatement);
            }
        } else if (stmt instanceof WhileStatement) {
            WhileStatement whileStmt = (WhileStatement) stmt;
            String condType = analyzeExpression(whileStmt.condition);
            if (!condType.equals("bool") && !condType.equals("any")) {
                throw new RuntimeException("Semantic Error: While condition must be a boolean. Found: " + condType);
            }
            analyzeStatement(whileStmt.body);
        } else if (stmt instanceof ForStatement) {
            ForStatement forStmt = (ForStatement) stmt;
            SymbolTable previous = currentScope;
            currentScope = new SymbolTable(previous);
            if (forStmt.init != null) {
                analyzeStatement(forStmt.init);
            }
            if (forStmt.condition != null) {
                String condType = analyzeExpression(forStmt.condition);
                if (!condType.equals("bool") && !condType.equals("any")) {
                    throw new RuntimeException("Semantic Error: For condition must be a boolean. Found: " + condType);
                }
            }
            if (forStmt.update != null) {
                analyzeStatement(forStmt.update);
            }
            analyzeStatement(forStmt.body);
            currentScope = previous;
        } else if (stmt instanceof SwitchStatement) {
            SwitchStatement switchStmt = (SwitchStatement) stmt;
            String exprType = analyzeExpression(switchStmt.expression);
            for (SwitchCase sc : switchStmt.cases) {
                String caseType = analyzeExpression(sc.value);
                if (!isTypeCompatible(exprType, caseType)) {
                    throw new RuntimeException("Semantic Error: Switch case expression type " + caseType + " is not compatible with switch expression type " + exprType + ".");
                }
                for (Statement caseStmt : sc.body) {
                    analyzeStatement(caseStmt);
                }
            }
        } else if (stmt instanceof FunctionDeclStatement) {
            FunctionDeclStatement func = (FunctionDeclStatement) stmt;
            if (currentScope.lookupLocal(func.functionName)) {
                throw new RuntimeException("Semantic Error: Duplicate declaration of function '" + func.functionName + "'.");
            }
            currentScope.define(new Symbol(func.functionName, "function", false, 0));

            SymbolTable previous = currentScope;
            currentScope = new SymbolTable(previous);
            for (FunctionDeclStatement.Parameter param : func.parameters) {
                if (currentScope.lookupLocal(param.name)) {
                    throw new RuntimeException("Semantic Error: Duplicate parameter name '" + param.name + "' in function '" + func.functionName + "'.");
                }
                currentScope.define(new Symbol(param.name, param.type, false, 0));
            }
            analyzeStatement(func.body);
            currentScope = previous;
        } else if (stmt instanceof ReturnStatement) {
            ReturnStatement ret = (ReturnStatement) stmt;
            if (ret.expression != null) {
                analyzeExpression(ret.expression);
            }
        } else if (stmt instanceof ExpressionStatement) {
            analyzeExpression(((ExpressionStatement) stmt).expression);
        }
    }

    private String analyzeExpression(Expression expr) {
        if (expr instanceof NumberExpression) {
            return "int";
        } else if (expr instanceof FloatLiteralExpression) {
            return "float";
        } else if (expr instanceof StringLiteralExpression) {
            return "string";
        } else if (expr instanceof BooleanLiteralExpression) {
            return "bool";
        } else if (expr instanceof VariableExpression) {
            VariableExpression var = (VariableExpression) expr;
            Symbol sym = currentScope.lookup(var.name);
            if (sym == null) {
                throw new RuntimeException("Semantic Error: Undefined variable '" + var.name + "'.");
            }
            return sym.type;
        } else if (expr instanceof BinaryExpression) {
            BinaryExpression bin = (BinaryExpression) expr;
            String left = analyzeExpression(bin.left);
            String right = analyzeExpression(bin.right);

            switch (bin.operator) {
                case PLUS:
                    if (left.equals("string") || right.equals("string")) {
                        return "string";
                    }
                    if (left.equals("float") || right.equals("float")) {
                        return "float";
                    }
                    return "int";
                case MINUS:
                case STAR:
                case SLASH:
                    if (left.equals("string") || right.equals("string")) {
                        throw new RuntimeException("Semantic Error: Operator " + bin.operator + " cannot be applied to strings.");
                    }
                    if (left.equals("float") || right.equals("float")) {
                        return "float";
                    }
                    return "int";
                case EQUAL_EQUAL:
                case NOT_EQUAL:
                case GREATER:
                case LESS:
                case GREATER_EQUAL:
                case LESS_EQUAL:
                    return "bool";
                default:
                    return "any";
            }
        } else if (expr instanceof UnaryExpression) {
            UnaryExpression un = (UnaryExpression) expr;
            String right = analyzeExpression(un.right);
            if (un.operator.equals("!")) {
                if (!right.equals("bool") && !right.equals("any")) {
                    throw new RuntimeException("Semantic Error: Operator ! can only be applied to booleans.");
                }
                return "bool";
            } else if (un.operator.equals("-")) {
                if (!right.equals("int") && !right.equals("float") && !right.equals("any")) {
                    throw new RuntimeException("Semantic Error: Operator - can only be applied to numbers.");
                }
                return right;
            }
            return "any";
        } else if (expr instanceof LogicalExpression) {
            LogicalExpression log = (LogicalExpression) expr;
            String left = analyzeExpression(log.left);
            String right = analyzeExpression(log.right);
            if ((!left.equals("bool") && !left.equals("any")) || (!right.equals("bool") && !right.equals("any"))) {
                throw new RuntimeException("Semantic Error: Logical operators " + log.operator + " can only be applied to booleans.");
            }
            return "bool";
        } else if (expr instanceof ArrayLiteralExpression) {
            ArrayLiteralExpression arr = (ArrayLiteralExpression) expr;
            for (Expression el : arr.elements) {
                analyzeExpression(el);
            }
            return "array";
        } else if (expr instanceof ArrayAccessExpression) {
            ArrayAccessExpression access = (ArrayAccessExpression) expr;
            Symbol sym = currentScope.lookup(access.arrayName);
            if (sym == null) {
                throw new RuntimeException("Semantic Error: Undefined array '" + access.arrayName + "'.");
            }
            String indexType = analyzeExpression(access.index);
            if (!indexType.equals("int") && !indexType.equals("any")) {
                throw new RuntimeException("Semantic Error: Array index must be an integer. Found: " + indexType);
            }
            return "any";
        } else if (expr instanceof FunctionCallExpression) {
            FunctionCallExpression call = (FunctionCallExpression) expr;
            Symbol sym = currentScope.lookup(call.functionName);
            if (sym == null) {
                throw new RuntimeException("Semantic Error: Undefined function '" + call.functionName + "'.");
            }
            for (Expression arg : call.arguments) {
                analyzeExpression(arg);
            }
            return "any";
        } else if (expr instanceof AssignmentStatement) {
            AssignmentStatement assign = (AssignmentStatement) expr;
            Symbol sym = currentScope.lookup(assign.variableName);
            if (sym == null) {
                throw new RuntimeException("Semantic Error: Undefined variable '" + assign.variableName + "'.");
            }
            return sym.type;
        } else if (expr instanceof ArrayAssignmentExpression) {
            ArrayAssignmentExpression arrAssign = (ArrayAssignmentExpression) expr;
            Symbol sym = currentScope.lookup(arrAssign.arrayName);
            if (sym == null) {
                throw new RuntimeException("Semantic Error: Undefined array '" + arrAssign.arrayName + "'.");
            }
            return "any";
        }
        return "any";
    }

    private boolean isTypeCompatible(String expected, String found) {
        if (expected.equals("any") || found.equals("any")) return true;
        if (expected.equals("float") && found.equals("int")) return true;
        return expected.equals(found);
    }

    public SymbolTable getGlobalScope() {
        return currentScope;
    }
}

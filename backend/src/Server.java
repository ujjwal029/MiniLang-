
import com.sun.net.httpserver.HttpServer;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import ast.Statement;
import ast.BlockStatement;
import ast.VarDeclStatement;
import ast.AssignmentStatement;
import ast.ArrayAssignmentExpression;
import ast.PrintStatement;
import ast.IfStatement;
import ast.WhileStatement;
import ast.ForStatement;
import ast.SwitchStatement;
import ast.SwitchCase;
import ast.FunctionDeclStatement;
import ast.ReturnStatement;
import ast.ExpressionStatement;
import ast.NumberExpression;
import ast.FloatLiteralExpression;
import ast.StringLiteralExpression;
import ast.BooleanLiteralExpression;
import ast.VariableExpression;
import ast.BinaryExpression;
import ast.UnaryExpression;
import ast.LogicalExpression;
import ast.ArrayLiteralExpression;
import ast.ArrayAccessExpression;
import ast.FunctionCallExpression;
import ast.ASTNode;

import lexer.Lexer;
import lexer.Token;
import parser.Parser;
import semantic.SemanticAnalyzer;
import codegen.ICGenerator;
import optimizer.Optimizer;
import interpreter.Interpreter;

import java.io.IOException;
import java.io.OutputStream;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.nio.charset.StandardCharsets;

public class Server {
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/compile", new CompileHandler());
        server.setExecutor(null);
        System.out.println("Java Custom MiniCompiler IDE Server is starting on port 8080...");
        server.start();
    }

    static class CompileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!"POST".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            InputStream is = exchange.getRequestBody();
            String sourceCode = new String(is.readAllBytes(), StandardCharsets.UTF_8);

            ByteArrayOutputStream outContent = new ByteArrayOutputStream();
            ByteArrayOutputStream errContent = new ByteArrayOutputStream();
            PrintStream originalOut = System.out;
            PrintStream originalErr = System.err;

            System.setOut(new PrintStream(outContent));
            System.setErr(new PrintStream(errContent));

            boolean success = true;
            String errorMessage = "";
            String responseJson = "";

            try {
                // 1. Lexing
                Lexer lexer = new Lexer(sourceCode);
                List<Token> tokens = lexer.tokenize();

                // 2. Parsing
                Parser parser = new Parser(tokens);
                List<Statement> statements = parser.parseProgram();

                // 3. Semantic Analysis
                SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
                semanticAnalyzer.analyze(statements);

                // 4. Intermediate Code Generation (on unoptimized AST)
                ICGenerator icg = new ICGenerator();
                List<String> tac = icg.generate(statements);

                // 5. Optimization (AST Constant Folding, DCE, Strength Reduction)
                Optimizer optimizer = new Optimizer();
                List<Statement> optimizedStatements = optimizer.optimize(statements);

                // 6. Optimized ICG (Three-Address Code of optimized AST)
                ICGenerator optimizedIcg = new ICGenerator();
                List<String> optimizedTac = optimizedIcg.generate(optimizedStatements);

                // 7. Execution (Interpreter runs optimized AST to ensure performance)
                Interpreter interpreter = new Interpreter();
                interpreter.interpret(optimizedStatements);

                // Revert streams to normal
                System.setOut(originalOut);
                System.setErr(originalErr);

                // Build rich diagnostic JSON Response
                String output = outContent.toString(StandardCharsets.UTF_8);
                String error = errContent.toString(StandardCharsets.UTF_8);

                // Build tokens list
                StringBuilder tokensJson = new StringBuilder();
                tokensJson.append("[");
                for (int i = 0; i < tokens.size(); i++) {
                    Token t = tokens.get(i);
                    tokensJson.append(String.format("{\"type\": \"%s\", \"value\": \"%s\", \"line\": %d}",
                            t.type.name(),
                            escapeJson(t.value),
                            t.line
                    ));
                    if (i < tokens.size() - 1) tokensJson.append(", ");
                }
                tokensJson.append("]");

                // Build AST Tree
                StringBuilder astJson = new StringBuilder();
                astJson.append("[");
                for (int i = 0; i < statements.size(); i++) {
                    astJson.append(astToJson(statements.get(i)));
                    if (i < statements.size() - 1) astJson.append(", ");
                }
                astJson.append("]");

                // Build Symbol Table
                StringBuilder symbolJson = new StringBuilder();
                symbolJson.append("[");
                int symIndex = 0;
                Map<String, semantic.Symbol> symbolsMap = semanticAnalyzer.getGlobalScope().getSymbols();
                for (Map.Entry<String, semantic.Symbol> entry : symbolsMap.entrySet()) {
                    semantic.Symbol sym = entry.getValue();
                    symbolJson.append(String.format("{\"name\": \"%s\", \"type\": \"%s\", \"scope\": \"Global\", \"isConst\": %b}",
                            escapeJson(sym.name),
                            escapeJson(sym.type),
                            sym.isConst
                    ));
                    symIndex++;
                    if (symIndex < symbolsMap.size()) symbolJson.append(", ");
                }
                symbolJson.append("]");

                // Build Three-Address Code lists
                StringBuilder tacJson = new StringBuilder();
                tacJson.append("[");
                for (int i = 0; i < tac.size(); i++) {
                    tacJson.append("\"").append(escapeJson(tac.get(i))).append("\"");
                    if (i < tac.size() - 1) tacJson.append(", ");
                }
                tacJson.append("]");

                StringBuilder optTacJson = new StringBuilder();
                optTacJson.append("[");
                for (int i = 0; i < optimizedTac.size(); i++) {
                    optTacJson.append("\"").append(escapeJson(optimizedTac.get(i))).append("\"");
                    if (i < optimizedTac.size() - 1) optTacJson.append(", ");
                }
                optTacJson.append("]");

                // Build execution steps for Debugger Mode
                StringBuilder debugJson = new StringBuilder();
                debugJson.append("[");
                List<Interpreter.DebugStep> steps = interpreter.getDebugSteps();
                for (int i = 0; i < steps.size(); i++) {
                    Interpreter.DebugStep step = steps.get(i);
                    debugJson.append("{");
                    debugJson.append("\"line\": ").append(step.line);
                    debugJson.append(", \"statement\": \"").append(escapeJson(step.statement)).append("\"");
                    debugJson.append(", \"memory\": {");
                    int memIdx = 0;
                    for (Map.Entry<String, String> entry : step.memory.entrySet()) {
                        debugJson.append("\"").append(escapeJson(entry.getKey())).append("\": \"").append(escapeJson(entry.getValue())).append("\"");
                        memIdx++;
                        if (memIdx < step.memory.size()) debugJson.append(", ");
                    }
                    debugJson.append("}");
                    debugJson.append(", \"output\": \"").append(escapeJson(step.output)).append("\"");
                    debugJson.append("}");
                    if (i < steps.size() - 1) debugJson.append(", ");
                }
                debugJson.append("]");

                responseJson = String.format("{\"success\": true, \"tokens\": %s, \"ast\": %s, \"symbolTable\": %s, \"tac\": %s, \"optimizedTac\": %s, \"debugSteps\": %s, \"output\": \"%s\", \"error\": \"%s\"}",
                        tokensJson.toString(),
                        astJson.toString(),
                        symbolJson.toString(),
                        tacJson.toString(),
                        optTacJson.toString(),
                        debugJson.toString(),
                        escapeJson(output),
                        escapeJson(error)
                );

            } catch (Exception e) {
                success = false;
                errorMessage = e.getMessage();
                System.setOut(originalOut);
                System.setErr(originalErr);
                responseJson = String.format("{\"success\": false, \"error\": \"%s\"}", escapeJson(errorMessage));
            }

            byte[] responseBytes = responseJson.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, responseBytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(responseBytes);
            os.close();
        }

        private static String astToJson(ASTNode node) {
            if (node == null) return "null";
            StringBuilder sb = new StringBuilder();
            sb.append("{");
            sb.append("\"type\": \"").append(node.getClass().getSimpleName()).append("\"");

            if (node instanceof BlockStatement) {
                sb.append(", \"statements\": [");
                List<Statement> stmts = ((BlockStatement) node).statements;
                for (int i = 0; i < stmts.size(); i++) {
                    sb.append(astToJson(stmts.get(i)));
                    if (i < stmts.size() - 1) sb.append(", ");
                }
                sb.append("]");
            } else if (node instanceof VarDeclStatement) {
                VarDeclStatement s = (VarDeclStatement) node;
                sb.append(", \"varType\": \"").append(s.type).append("\"");
                sb.append(", \"name\": \"").append(escapeJson(s.variableName)).append("\"");
                sb.append(", \"value\": ").append(astToJson(s.expression));
                sb.append(", \"isConst\": ").append(s.isConst);
                sb.append(", \"line\": ").append(s.line);
            } else if (node instanceof AssignmentStatement) {
                AssignmentStatement s = (AssignmentStatement) node;
                sb.append(", \"name\": \"").append(escapeJson(s.variableName)).append("\"");
                sb.append(", \"value\": ").append(astToJson(s.expression));
                sb.append(", \"line\": ").append(s.line);
            } else if (node instanceof ArrayAssignmentExpression) {
                ArrayAssignmentExpression s = (ArrayAssignmentExpression) node;
                sb.append(", \"name\": \"").append(escapeJson(s.arrayName)).append("\"");
                sb.append(", \"index\": ").append(astToJson(s.index));
                sb.append(", \"value\": ").append(astToJson(s.value));
                sb.append(", \"line\": ").append(s.line);
            } else if (node instanceof PrintStatement) {
                PrintStatement s = (PrintStatement) node;
                sb.append(", \"value\": ").append(astToJson(s.expression));
                sb.append(", \"line\": ").append(s.line);
            } else if (node instanceof IfStatement) {
                IfStatement s = (IfStatement) node;
                sb.append(", \"condition\": ").append(astToJson(s.condition));
                sb.append(", \"thenBranch\": ").append(astToJson(s.thenStatement));
                sb.append(", \"elseBranch\": ").append(astToJson(s.elseStatement));
                sb.append(", \"line\": ").append(s.line);
            } else if (node instanceof WhileStatement) {
                WhileStatement s = (WhileStatement) node;
                sb.append(", \"condition\": ").append(astToJson(s.condition));
                sb.append(", \"body\": ").append(astToJson(s.body));
                sb.append(", \"line\": ").append(s.line);
            } else if (node instanceof ForStatement) {
                ForStatement s = (ForStatement) node;
                sb.append(", \"init\": ").append(astToJson(s.init));
                sb.append(", \"condition\": ").append(astToJson(s.condition));
                sb.append(", \"update\": ").append(astToJson(s.update));
                sb.append(", \"body\": ").append(astToJson(s.body));
                sb.append(", \"line\": ").append(s.line);
            } else if (node instanceof SwitchStatement) {
                SwitchStatement s = (SwitchStatement) node;
                sb.append(", \"expression\": ").append(astToJson(s.expression));
                sb.append(", \"cases\": [");
                for (int i = 0; i < s.cases.size(); i++) {
                    SwitchCase sc = s.cases.get(i);
                    sb.append("{");
                    sb.append("\"value\": ").append(astToJson(sc.value));
                    sb.append(", \"body\": [");
                    for (int j = 0; j < sc.body.size(); j++) {
                        sb.append(astToJson(sc.body.get(j)));
                        if (j < sc.body.size() - 1) sb.append(", ");
                    }
                    sb.append("]");
                    sb.append("}");
                    if (i < s.cases.size() - 1) sb.append(", ");
                }
                sb.append("]");
                sb.append(", \"line\": ").append(s.line);
            } else if (node instanceof FunctionDeclStatement) {
                FunctionDeclStatement s = (FunctionDeclStatement) node;
                sb.append(", \"name\": \"").append(escapeJson(s.functionName)).append("\"");
                sb.append(", \"parameters\": [");
                for (int i = 0; i < s.parameters.size(); i++) {
                    FunctionDeclStatement.Parameter p = s.parameters.get(i);
                    sb.append("{\"type\": \"").append(escapeJson(p.type)).append("\", \"name\": \"").append(escapeJson(p.name)).append("\"}");
                    if (i < s.parameters.size() - 1) sb.append(", ");
                }
                sb.append("]");
                sb.append(", \"body\": ").append(astToJson(s.body));
                sb.append(", \"line\": ").append(s.line);
            } else if (node instanceof ReturnStatement) {
                ReturnStatement s = (ReturnStatement) node;
                sb.append(", \"value\": ").append(astToJson(s.expression));
                sb.append(", \"line\": ").append(s.line);
            } else if (node instanceof ExpressionStatement) {
                ExpressionStatement s = (ExpressionStatement) node;
                sb.append(", \"expression\": ").append(astToJson(s.expression));
                sb.append(", \"line\": ").append(s.line);
            } else if (node instanceof NumberExpression) {
                sb.append(", \"value\": ").append(((NumberExpression) node).value);
            } else if (node instanceof FloatLiteralExpression) {
                sb.append(", \"value\": ").append(((FloatLiteralExpression) node).value);
            } else if (node instanceof StringLiteralExpression) {
                sb.append(", \"value\": \"").append(escapeJson(((StringLiteralExpression) node).value)).append("\"");
            } else if (node instanceof BooleanLiteralExpression) {
                sb.append(", \"value\": ").append(((BooleanLiteralExpression) node).value);
            } else if (node instanceof VariableExpression) {
                sb.append(", \"name\": \"").append(escapeJson(((VariableExpression) node).name)).append("\"");
            } else if (node instanceof BinaryExpression) {
                BinaryExpression s = (BinaryExpression) node;
                sb.append(", \"left\": ").append(astToJson(s.left));
                sb.append(", \"operator\": \"").append(escapeJson(s.operator.name())).append("\"");
                sb.append(", \"right\": ").append(astToJson(s.right));
            } else if (node instanceof UnaryExpression) {
                UnaryExpression s = (UnaryExpression) node;
                sb.append(", \"operator\": \"").append(escapeJson(s.operator)).append("\"");
                sb.append(", \"right\": ").append(astToJson(s.right));
            } else if (node instanceof LogicalExpression) {
                LogicalExpression s = (LogicalExpression) node;
                sb.append(", \"left\": ").append(astToJson(s.left));
                sb.append(", \"operator\": \"").append(escapeJson(s.operator)).append("\"");
                sb.append(", \"right\": ").append(astToJson(s.right));
            } else if (node instanceof ArrayLiteralExpression) {
                ArrayLiteralExpression s = (ArrayLiteralExpression) node;
                sb.append(", \"elements\": [");
                for (int i = 0; i < s.elements.size(); i++) {
                    sb.append(astToJson(s.elements.get(i)));
                    if (i < s.elements.size() - 1) sb.append(", ");
                }
                sb.append("]");
            } else if (node instanceof ArrayAccessExpression) {
                ArrayAccessExpression s = (ArrayAccessExpression) node;
                sb.append(", \"name\": \"").append(escapeJson(s.arrayName)).append("\"");
                sb.append(", \"index\": ").append(astToJson(s.index));
            } else if (node instanceof FunctionCallExpression) {
                FunctionCallExpression s = (FunctionCallExpression) node;
                sb.append(", \"name\": \"").append(escapeJson(s.functionName)).append("\"");
                sb.append(", \"arguments\": [");
                for (int i = 0; i < s.arguments.size(); i++) {
                    sb.append(astToJson(s.arguments.get(i)));
                    if (i < s.arguments.size() - 1) sb.append(", ");
                }
                sb.append("]");
            }

            sb.append("}");
            return sb.toString();
        }

        private static String escapeJson(String str) {
            if (str == null) return "";
            return str.replace("\\", "\\\\")
                      .replace("\"", "\\\"")
                      .replace("\b", "\\b")
                      .replace("\f", "\\f")
                      .replace("\n", "\\n")
                      .replace("\r", "\\r")
                      .replace("\t", "\\t");
        }
    }
}

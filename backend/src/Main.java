import ast.Statement;
import interpreter.Interpreter;
import lexer.Lexer;
import lexer.Token;
import parser.Parser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Usage: java Main <path_to_script>");
            System.exit(1);
        }

        String path = args[0];
        try {
            // 6. Main program: Read input file
            String source = new String(Files.readAllBytes(Paths.get(path)));

            // Pass through lexer
            Lexer lexer = new Lexer(source);
            List<Token> tokens = lexer.tokenize();

            // Pass through parser -> AST
            Parser parser = new Parser(tokens);
            List<Statement> statements = parser.parseProgram();

            // Pass through interpreter
            Interpreter interpreter = new Interpreter();
            interpreter.interpret(statements);

        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
        } catch (RuntimeException e) {
            System.err.println(e.getMessage());
        }
    }
}

package com.harini.complexity_analyzer;

import com.github.javaparser.ParseProblemException;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.WhileStmt;
import org.springframework.stereotype.Service;
import com.github.javaparser.ast.ArrayCreationLevel;
import com.github.javaparser.ast.expr.ArrayCreationExpr;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class AnalyzerService {

    public AnalyzeResponse analyze(String code) {
        if (code == null || code.isBlank()) {
            return new AnalyzeResponse("?", "?", "Please paste some Java code.");
        }
        CompilationUnit cu;
        try {
            cu = parseFlexibly(code);
        } catch (ParseProblemException e) {
            return new AnalyzeResponse("?", "?",
                    "Could not read this as Java code. Check for missing brackets or semicolons.");
        }

        List<Node> loops = new ArrayList<>();
        loops.addAll(cu.findAll(ForStmt.class));
        loops.addAll(cu.findAll(WhileStmt.class));
        loops.addAll(cu.findAll(DoStmt.class));
        loops.addAll(cu.findAll(ForEachStmt.class));

        int bestLinear = 0;
        int bestLog = 0;
        for (Node loop : loops) {
            int[] counts = countsFor(loop);
            int linear = counts[0];
            int log = counts[1];
            if (linear > bestLinear || (linear == bestLinear && log > bestLog)) {
                bestLinear = linear;
                bestLog = log;
            }
        }

        String time = format(bestLinear, bestLog);
        String space = "?";
        String explanation;
if (bestLinear == 0 && bestLog == 0) {
    explanation = "No loops or recursion found, so time is constant.";
} else {
    explanation = "The deepest loop nesting has " + bestLinear
            + " linear and " + bestLog + " logarithmic loop(s), which gives " + time + ".";
}

        // recursion check: the first recursive method found decides the result
        for (MethodDeclaration m : cu.findAll(MethodDeclaration.class)) {
            int calls = countSelfCalls(m);
            if (calls == 0) {
                continue;
            }
            boolean halves = methodHalves(m);
            boolean loopInside = hasLoop(m);

            if (calls == 1 && halves) {
                time = "O(log n)";
                space = "O(log n)";
            } else if (calls == 1) {
                time = "O(n)";
                space = "O(n)";
            } else if (halves) {
                time = loopInside ? "O(n log n)" : "O(n)";
                space = "O(log n)";
            } else {
                time = "O(2^n)";
                space = "O(n)";
            }
            explanation = "Recursive method '" + m.getNameAsString() + "' calls itself "
                    + calls + " time(s)" + (halves ? ", and the input is divided." : ".");
            break;
        }
if (space.equals("?")) {
    space = estimateSpace(cu);
    explanation = explanation + " Space is " + space
            + (space.equals("O(1)")
                ? ": no input-sized arrays or growing collections were found."
                : ": an input-sized array or growing collection was found.");
}
        return new AnalyzeResponse(time, space, explanation);
    }

    private int countSelfCalls(MethodDeclaration m) {
        int count = 0;
        for (MethodCallExpr call : m.findAll(MethodCallExpr.class)) {
            if (call.getNameAsString().equals(m.getNameAsString()) && call.getScope().isEmpty()) {
                count = count + 1;
            }
        }
        return count;
    }
    private String estimateSpace(CompilationUnit cu) {
    int maxDims = 0;

    // arrays whose size is not a fixed number, like new int[n] or new int[n][m]
    for (ArrayCreationExpr ac : cu.findAll(ArrayCreationExpr.class)) {
        int dims = 0;
        for (ArrayCreationLevel level : ac.getLevels()) {
            if (level.getDimension().isPresent()
                    && !(level.getDimension().get() instanceof IntegerLiteralExpr)) {
                dims = dims + 1;
            }
        }
        if (dims > maxDims) {
            maxDims = dims;
        }
    }

    // collections that grow inside a loop
    if (maxDims == 0) {
        for (MethodCallExpr call : cu.findAll(MethodCallExpr.class)) {
            String name = call.getNameAsString();
            boolean adds = name.equals("add") || name.equals("put") || name.equals("push")
                    || name.equals("offer") || name.equals("addLast") || name.equals("addFirst");
            if (adds && isInsideLoop(call)) {
                maxDims = 1;
                break;
            }
        }
    }

    if (maxDims == 0) {
        return "O(1)";
    }
    if (maxDims == 1) {
        return "O(n)";
    }
    return "O(n^" + maxDims + ")";
}

private boolean isInsideLoop(Node n) {
    Optional<Node> p = n.getParentNode();
    while (p.isPresent()) {
        if (isLoop(p.get())) {
            return true;
        }
        p = p.get().getParentNode();
    }
    return false;
}

    // true if the method divides or shifts something anywhere (like n/2 or (l+r)/2)
    private boolean methodHalves(MethodDeclaration m) {
        for (BinaryExpr b : m.findAll(BinaryExpr.class)) {
            BinaryExpr.Operator op = b.getOperator();
            if (op == BinaryExpr.Operator.DIVIDE
                    || op == BinaryExpr.Operator.SIGNED_RIGHT_SHIFT
                    || op == BinaryExpr.Operator.UNSIGNED_RIGHT_SHIFT) {
                return true;
            }
        }
        for (AssignExpr a : m.findAll(AssignExpr.class)) {
            if (a.getOperator() == AssignExpr.Operator.DIVIDE) {
                return true;
            }
        }
        return false;
    }

    private boolean hasLoop(Node n) {
        for (Node child : n.findAll(Node.class)) {
            if (isLoop(child)) {
                return true;
            }
        }
        return false;
    }

    // tries: full class -> methods only -> plain statements
    private CompilationUnit parseFlexibly(String code) {
        try {
            return StaticJavaParser.parse(code);
        } catch (ParseProblemException e) {
            // not a full class, try the next shape
        }
        try {
            return StaticJavaParser.parse("class Wrapper {\n" + code + "\n}");
        } catch (ParseProblemException e) {
            // not methods either, try plain statements
        }
        return StaticJavaParser.parse("class Wrapper { void wrapper() {\n" + code + "\n} }");
    }

    // returns {linear loops, log loops} on the path from this loop up to the top
    private int[] countsFor(Node loop) {
        int linear = 0;
        int log = 0;
        Optional<Node> current = Optional.of(loop);
        while (current.isPresent()) {
            Node node = current.get();
            if (isLoop(node)) {
                if (isLogLoop(node)) {
                    log = log + 1;
                } else {
                    linear = linear + 1;
                }
            }
            current = node.getParentNode();
        }
        return new int[] { linear, log };
    }

    private String format(int linear, int log) {
        if (linear == 0 && log == 0) {
            return "O(1)";
        }
        String result = "O(";
        if (linear == 1) {
            result = result + "n";
        } else if (linear > 1) {
            result = result + "n^" + linear;
        }
        if (log > 0) {
            if (linear > 0) {
                result = result + " ";
            }
            result = result + (log == 1 ? "log n" : "(log n)^" + log);
        }
        return result + ")";
    }

    private boolean isLoop(Node n) {
        return n instanceof ForStmt
                || n instanceof WhileStmt
                || n instanceof DoStmt
                || n instanceof ForEachStmt;
    }

    private boolean isLogLoop(Node n) {
        if (n instanceof ForStmt f) {
            for (Expression e : f.getUpdate()) {
                if (e instanceof AssignExpr a && isScaling(a)) {
                    return true;
                }
            }
        } else if (n instanceof WhileStmt w) {
            return bodyHasScaling(w.getBody());
        } else if (n instanceof DoStmt d) {
            return bodyHasScaling(d.getBody());
        }
        return false;
    }

    private boolean bodyHasScaling(Node body) {
        for (AssignExpr a : body.findAll(AssignExpr.class)) {
            if (isScaling(a)) {
                return true;
            }
        }
        return false;
    }

    // true for  i *= 2,  i /= 2,  i = i * 2,  i = i / 2
    private boolean isScaling(AssignExpr a) {
        AssignExpr.Operator op = a.getOperator();
        if (op == AssignExpr.Operator.MULTIPLY || op == AssignExpr.Operator.DIVIDE) {
            return true;
        }
        if (op == AssignExpr.Operator.ASSIGN && a.getValue() instanceof BinaryExpr b) {
            return b.getOperator() == BinaryExpr.Operator.MULTIPLY
                    || b.getOperator() == BinaryExpr.Operator.DIVIDE;
        }
        return false;
    }
}
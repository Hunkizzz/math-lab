package org.example.interviewlab.math.core;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Small educational expression AST. It intentionally supports a documented subset of functions;
 * it is not a replacement for a full computer-algebra system.
 */
public sealed interface Expr permits Expr.Num, Expr.Var, Expr.Neg, Expr.Add, Expr.Sub,
        Expr.Mul, Expr.Div, Expr.Pow, Expr.Func {

    static Expr parse(String text) {
        return ExprParser.parse(text);
    }

    static Expr num(double value) {
        return new Num(value);
    }

    static Expr var(String name) {
        return new Var(name);
    }

    static Expr add(Expr a, Expr b) {
        return Symbolic.simplify(new Add(a, b));
    }

    static Expr sub(Expr a, Expr b) {
        return Symbolic.simplify(new Sub(a, b));
    }

    static Expr mul(Expr a, Expr b) {
        return Symbolic.simplify(new Mul(a, b));
    }

    static Expr div(Expr a, Expr b) {
        return Symbolic.simplify(new Div(a, b));
    }

    static Expr pow(Expr a, Expr b) {
        return Symbolic.simplify(new Pow(a, b));
    }

    static Expr func(String name, Expr arg) {
        return new Func(name, arg);
    }

    private static String wrap(Expr expr, int precedence) {
        String text = expr.toText();
        if (precedenceOf(expr) < precedence) {
            return "(" + text + ")";
        }
        return text;
    }

    private static int precedenceOf(Expr expr) {
        if (expr instanceof Add || expr instanceof Sub) {
            return 1;
        }
        if (expr instanceof Mul || expr instanceof Div) {
            return 2;
        }
        if (expr instanceof Pow) {
            return 3;
        }
        if (expr instanceof Neg) {
            return 4;
        }
        return 10;
    }

    double eval(Map<String, Double> variables);

    default double eval() {
        return eval(Map.of());
    }

    default Set<String> vars() {
        Set<String> result = new LinkedHashSet<>();
        collectVars(result);
        return result;
    }

    void collectVars(Set<String> target);

    String toText();

    record Num(double value) implements Expr {
        @Override
        public double eval(Map<String, Double> variables) {
            return value;
        }

        @Override
        public void collectVars(Set<String> target) {
        }

        @Override
        public String toText() {
            if (Math.abs(value - Math.rint(value)) < 1e-12) {
                return Long.toString(Math.round(value));
            }
            return Double.toString(value);
        }
    }

    record Var(String name) implements Expr {
        @Override
        public double eval(Map<String, Double> variables) {
            Double value = variables.get(name);
            if (value == null) {
                throw new IllegalArgumentException("Нет значения переменной " + name);
            }
            return value;
        }

        @Override
        public void collectVars(Set<String> target) {
            target.add(name);
        }

        @Override
        public String toText() {
            return name;
        }
    }

    record Neg(Expr value) implements Expr {
        @Override
        public double eval(Map<String, Double> variables) {
            return -value.eval(variables);
        }

        @Override
        public void collectVars(Set<String> target) {
            value.collectVars(target);
        }

        @Override
        public String toText() {
            return "-" + wrap(value, 4);
        }
    }

    record Add(Expr left, Expr right) implements Expr {
        @Override
        public double eval(Map<String, Double> variables) {
            return left.eval(variables) + right.eval(variables);
        }

        @Override
        public void collectVars(Set<String> target) {
            left.collectVars(target);
            right.collectVars(target);
        }

        @Override
        public String toText() {
            return wrap(left, 1) + " + " + wrap(right, 1);
        }
    }

    record Sub(Expr left, Expr right) implements Expr {
        @Override
        public double eval(Map<String, Double> variables) {
            return left.eval(variables) - right.eval(variables);
        }

        @Override
        public void collectVars(Set<String> target) {
            left.collectVars(target);
            right.collectVars(target);
        }

        @Override
        public String toText() {
            return wrap(left, 1) + " − " + wrap(right, 2);
        }
    }

    record Mul(Expr left, Expr right) implements Expr {
        @Override
        public double eval(Map<String, Double> variables) {
            return left.eval(variables) * right.eval(variables);
        }

        @Override
        public void collectVars(Set<String> target) {
            left.collectVars(target);
            right.collectVars(target);
        }

        @Override
        public String toText() {
            return wrap(left, 2) + "·" + wrap(right, 3);
        }
    }

    record Div(Expr left, Expr right) implements Expr {
        @Override
        public double eval(Map<String, Double> variables) {
            return left.eval(variables) / right.eval(variables);
        }

        @Override
        public void collectVars(Set<String> target) {
            left.collectVars(target);
            right.collectVars(target);
        }

        @Override
        public String toText() {
            return wrap(left, 2) + "/" + wrap(right, 3);
        }
    }

    record Pow(Expr base, Expr exponent) implements Expr {
        @Override
        public double eval(Map<String, Double> variables) {
            return Math.pow(base.eval(variables), exponent.eval(variables));
        }

        @Override
        public void collectVars(Set<String> target) {
            base.collectVars(target);
            exponent.collectVars(target);
        }

        @Override
        public String toText() {
            return wrap(base, 3) + "^" + wrap(exponent, 4);
        }
    }

    record Func(String name, Expr argument) implements Expr {
        @Override
        public double eval(Map<String, Double> variables) {
            double x = argument.eval(variables);
            return switch (name) {
                case "sin" -> Math.sin(x);
                case "cos" -> Math.cos(x);
                case "tan" -> Math.tan(x);
                case "exp" -> Math.exp(x);
                case "ln", "log" -> Math.log(x);
                case "sqrt" -> Math.sqrt(x);
                case "abs" -> Math.abs(x);
                case "atan" -> Math.atan(x);
                default -> throw new IllegalArgumentException("Неизвестная функция " + name);
            };
        }

        @Override
        public void collectVars(Set<String> target) {
            argument.collectVars(target);
        }

        @Override
        public String toText() {
            return name + "(" + argument.toText() + ")";
        }
    }
}

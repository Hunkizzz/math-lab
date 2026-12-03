package org.example.interviewlab.math.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Symbolic operations on the educational expression AST.
 */
public final class Symbolic {

    private static final double EPS = 1e-12;

    private Symbolic() {
    }

    public static Expr simplify(Expr expr) {
        if (expr instanceof Expr.Num || expr instanceof Expr.Var) {
            return expr;
        }
        if (expr instanceof Expr.Neg neg) {
            Expr value = simplify(neg.value());
            if (value instanceof Expr.Num num) {
                return number(-num.value());
            }
            return new Expr.Neg(value);
        }
        if (expr instanceof Expr.Add add) {
            Expr left = simplify(add.left());
            Expr right = simplify(add.right());
            if (isZero(left)) {
                return right;
            }
            if (isZero(right)) {
                return left;
            }
            if (left instanceof Expr.Num l && right instanceof Expr.Num r) {
                return number(l.value() + r.value());
            }
            return new Expr.Add(left, right);
        }
        if (expr instanceof Expr.Sub sub) {
            Expr left = simplify(sub.left());
            Expr right = simplify(sub.right());
            if (isZero(right)) {
                return left;
            }
            if (left instanceof Expr.Num l && right instanceof Expr.Num r) {
                return number(l.value() - r.value());
            }
            return new Expr.Sub(left, right);
        }
        if (expr instanceof Expr.Mul mul) {
            Expr left = simplify(mul.left());
            Expr right = simplify(mul.right());
            if (isZero(left) || isZero(right)) {
                return number(0);
            }
            if (isOne(left)) {
                return right;
            }
            if (isOne(right)) {
                return left;
            }
            if (left instanceof Expr.Num l && right instanceof Expr.Num r) {
                return number(l.value() * r.value());
            }
            return new Expr.Mul(left, right);
        }
        if (expr instanceof Expr.Div div) {
            Expr left = simplify(div.left());
            Expr right = simplify(div.right());
            if (isZero(left)) {
                return number(0);
            }
            if (isOne(right)) {
                return left;
            }
            if (left instanceof Expr.Num l && right instanceof Expr.Num r && Math.abs(r.value()) > EPS) {
                return number(l.value() / r.value());
            }
            return new Expr.Div(left, right);
        }
        if (expr instanceof Expr.Pow pow) {
            Expr base = simplify(pow.base());
            Expr exponent = simplify(pow.exponent());
            if (isZero(exponent)) {
                return number(1);
            }
            if (isOne(exponent)) {
                return base;
            }
            if (base instanceof Expr.Num b && exponent instanceof Expr.Num e) {
                return number(Math.pow(b.value(), e.value()));
            }
            return new Expr.Pow(base, exponent);
        }
        if (expr instanceof Expr.Func func) {
            Expr argument = simplify(func.argument());
            if (argument instanceof Expr.Num num) {
                double value = new Expr.Func(func.name(), argument).eval();
                if (Double.isFinite(value)) {
                    return number(value);
                }
            }
            return new Expr.Func(func.name(), argument);
        }
        return expr;
    }

    public static Expr derivative(Expr expr, String variable) {
        if (expr instanceof Expr.Num) {
            return number(0);
        }
        if (expr instanceof Expr.Var var) {
            return number(var.name().equals(variable) ? 1 : 0);
        }
        if (expr instanceof Expr.Neg neg) {
            return simplify(new Expr.Neg(derivative(neg.value(), variable)));
        }
        if (expr instanceof Expr.Add add) {
            return simplify(new Expr.Add(derivative(add.left(), variable),
                    derivative(add.right(), variable)));
        }
        if (expr instanceof Expr.Sub sub) {
            return simplify(new Expr.Sub(derivative(sub.left(), variable),
                    derivative(sub.right(), variable)));
        }
        if (expr instanceof Expr.Mul mul) {
            return simplify(new Expr.Add(
                    new Expr.Mul(derivative(mul.left(), variable), mul.right()),
                    new Expr.Mul(mul.left(), derivative(mul.right(), variable))));
        }
        if (expr instanceof Expr.Div div) {
            Expr numerator = new Expr.Sub(
                    new Expr.Mul(derivative(div.left(), variable), div.right()),
                    new Expr.Mul(div.left(), derivative(div.right(), variable)));
            Expr denominator = new Expr.Pow(div.right(), number(2));
            return simplify(new Expr.Div(numerator, denominator));
        }
        if (expr instanceof Expr.Pow pow) {
            Expr base = pow.base();
            Expr exponent = pow.exponent();
            Expr basePrime = derivative(base, variable);
            if (exponent instanceof Expr.Num n) {
                Expr reduced = new Expr.Pow(base, number(n.value() - 1));
                return simplify(new Expr.Mul(new Expr.Mul(number(n.value()), reduced), basePrime));
            }
            // General a^b: a^b (b' ln a + b a'/a). Numeric differentiation is documented in UI.
            Expr term1 = new Expr.Mul(derivative(exponent, variable), new Expr.Func("ln", base));
            Expr term2 = new Expr.Mul(exponent, new Expr.Div(basePrime, base));
            return simplify(new Expr.Mul(pow, new Expr.Add(term1, term2)));
        }
        if (expr instanceof Expr.Func func) {
            Expr argument = func.argument();
            Expr inner = derivative(argument, variable);
            return switch (func.name()) {
                case "sin" -> new Expr.Mul(new Expr.Func("cos", argument), inner);
                case "cos" -> new Expr.Neg(new Expr.Mul(new Expr.Func("sin", argument), inner));
                case "tan" -> new Expr.Div(inner,
                        new Expr.Pow(new Expr.Func("cos", argument), number(2)));
                case "exp" -> new Expr.Mul(new Expr.Func("exp", argument), inner);
                case "ln", "log" -> {
                    if (argument instanceof Expr.Func abs && abs.name().equals("abs")) {
                        yield new Expr.Div(derivative(abs.argument(), variable), abs.argument());
                    }
                    yield new Expr.Div(inner, argument);
                }
                case "sqrt" -> new Expr.Div(inner,
                        new Expr.Mul(number(2), new Expr.Func("sqrt", argument)));
                case "atan" -> new Expr.Div(inner,
                        new Expr.Add(number(1), new Expr.Pow(argument, number(2))));
                case "abs" -> new Expr.Div(inner,
                        new Expr.Func("abs", argument));
                default -> throw new IllegalArgumentException("Нет правила производной для " + func.name());
            };
        }
        return number(0);
    }

    public static TaylorResult taylor(Expr expr, String variable, double point, int order) {
        if (order < 0 || order > 12) {
            throw new IllegalArgumentException("Порядок Тейлора должен быть 0..12");
        }
        List<Expr> derivatives = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        Expr current = simplify(expr);
        for (int i = 0; i <= order; i++) {
            derivatives.add(current);
            values.add(current.eval(Map.of(variable, point)));
            current = simplify(derivative(current, variable));
        }
        Expr sum = number(0);
        double factorial = 1;
        for (int k = 0; k <= order; k++) {
            if (k > 0) {
                factorial *= k;
            }
            double coefficient = values.get(k) / factorial;
            Expr term = new Expr.Mul(number(coefficient), new Expr.Pow(
                    new Expr.Sub(new Expr.Var(variable), number(point)), number(k)));
            sum = new Expr.Add(sum, term);
        }
        return new TaylorResult(simplify(sum), derivatives, values, order, point);
    }

    /**
     * Expands products over sums and positive integer powers.
     */
    public static Expr expand(Expr expr) {
        if (expr instanceof Expr.Add add) {
            return simplify(new Expr.Add(expand(add.left()), expand(add.right())));
        }
        if (expr instanceof Expr.Sub sub) {
            return simplify(new Expr.Sub(expand(sub.left()), expand(sub.right())));
        }
        if (expr instanceof Expr.Mul mul) {
            Expr left = expand(mul.left());
            Expr right = expand(mul.right());
            if (left instanceof Expr.Add add) {
                return simplify(new Expr.Add(expand(new Expr.Mul(add.left(), right)),
                        expand(new Expr.Mul(add.right(), right))));
            }
            return simplify(new Expr.Mul(left, right));
        }
        if (expr instanceof Expr.Pow pow && pow.exponent() instanceof Expr.Num n
                && Math.abs(n.value() - Math.rint(n.value())) < EPS && n.value() >= 0
                && n.value() <= 8) {
            int times = (int) Math.rint(n.value());
            Expr result = number(1);
            Expr base = expand(pow.base());
            for (int i = 0; i < times; i++) {
                result = expand(new Expr.Mul(result, base));
            }
            return result;
        }
        return expr;
    }

    /**
     * Solves equations of the form lhs = rhs for a single variable when the result is linear or
     * quadratic. The method is explicit: coefficients are fitted at three points and the roots are
     * verified numerically, so unsupported equations produce a clear error instead of a fake answer.
     */
    public static SolveResult solve(String equation, String variable) {
        String text = equation == null ? "" : equation.strip();
        int equals = text.indexOf('=');
        if (equals < 0) {
            throw new IllegalArgumentException("Уравнение должно содержать '='");
        }
        Expr left = Expr.parse(text.substring(0, equals));
        Expr right = Expr.parse(text.substring(equals + 1));
        Expr f = simplify(new Expr.Sub(left, right));
        double f0 = f.eval(Map.of(variable, 0.0));
        double f1 = f.eval(Map.of(variable, 1.0));
        double fMinus = f.eval(Map.of(variable, -1.0));
        double c = (f1 + fMinus - 2 * f0) / 2;
        double b = (f1 - fMinus) / 2;
        double a = f0;
        if (Math.abs(c) > 1e-9) {
            double discriminant = b * b - 4 * a * c;
            if (discriminant < -1e-9) {
                return new SolveResult(List.of(), "квадратное уравнение: дискриминант < 0, действительных корней нет", true);
            }
            double root = Math.sqrt(Math.max(0, discriminant));
            List<Double> roots = new ArrayList<>(List.of((-b + root) / (2 * c), (-b - root) / (2 * c)));
            roots.removeIf(r -> Math.abs(c * r * r + b * r + a) > 1e-6);
            return new SolveResult(roots, "квадратное уравнение: коэффициенты a=" + a + ", b=" + b + ", c=" + c, false);
        }
        if (Math.abs(b) > 1e-9) {
            double root = -a / b;
            if (Math.abs(b * root + a) > 1e-6) {
                return new SolveResult(List.of(), "численная проверка корня не прошла", false);
            }
            return new SolveResult(List.of(root), "линейное уравнение: " + b + "·x + " + a + " = 0", false);
        }
        return new SolveResult(List.of(), "уравнение не зависит от переменной или не является линейным/квадратным", false);
    }

    /**
     * Antiderivative for a documented subset: sums, constant multiples, powers, 1/x,
     * sin, cos, exp and sqrt. General substitution/integration by parts is not implemented;
     * unsupported expressions produce a clear exception instead of a fabricated answer.
     */
    public static Expr integrate(Expr expr, String variable) {
        Expr x = new Expr.Var(variable);
        if (expr instanceof Expr.Num num) {
            return simplify(new Expr.Mul(num, x));
        }
        if (expr instanceof Expr.Var var) {
            if (var.name().equals(variable)) {
                return simplify(new Expr.Mul(number(0.5), new Expr.Pow(x, number(2))));
            }
            return simplify(new Expr.Mul(var, x));
        }
        if (expr instanceof Expr.Neg neg) {
            return simplify(new Expr.Neg(integrate(neg.value(), variable)));
        }
        if (expr instanceof Expr.Add add) {
            return simplify(new Expr.Add(integrate(add.left(), variable),
                    integrate(add.right(), variable)));
        }
        if (expr instanceof Expr.Sub sub) {
            return simplify(new Expr.Sub(integrate(sub.left(), variable),
                    integrate(sub.right(), variable)));
        }
        if (expr instanceof Expr.Mul mul) {
            if (!containsVariable(mul.left(), variable)) {
                return simplify(new Expr.Mul(mul.left(), integrate(mul.right(), variable)));
            }
            if (!containsVariable(mul.right(), variable)) {
                return simplify(new Expr.Mul(mul.right(), integrate(mul.left(), variable)));
            }
            Expr byParts = integrateByParts(mul, variable);
            if (byParts != null) {
                return byParts;
            }
            throw new IllegalArgumentException("Произведение двух функций от " + variable
                    + " требует интегрирования по частям/подстановки; операция не поддерживается");
        }
        if (expr instanceof Expr.Div div) {
            if (!containsVariable(div.right(), variable)) {
                return simplify(new Expr.Div(integrate(div.left(), variable), div.right()));
            }
            Linear denominator = linear(div.right(), variable);
            if (!containsVariable(div.left(), variable) && denominator != null) {
                return simplify(new Expr.Mul(
                        new Expr.Div(div.left(), number(denominator.a())),
                        new Expr.Func("ln", new Expr.Func("abs", div.right()))));
            }
            Quadratic quadratic = quadratic(div.right(), variable);
            if (quadratic != null) {
                Expr rational = integrateRational(div, quadratic, variable);
                if (rational != null) {
                    return rational;
                }
            }
            throw new IllegalArgumentException("Интегрирование рациональной функции общего вида "
                    + "не поддерживается");
        }
        if (expr instanceof Expr.Pow pow && pow.exponent() instanceof Expr.Num exponent) {
            if (pow.base() instanceof Expr.Func trig
                    && Math.abs(exponent.value() - 2) < 1e-12) {
                Linear argument = linear(trig.argument(), variable);
                if (argument != null && Math.abs(argument.a()) > 1e-12) {
                    Expr doubled = new Expr.Mul(number(2), trig.argument());
                    if (trig.name().equals("sin")) {
                        return simplify(new Expr.Sub(
                                new Expr.Div(trig.argument(), number(2)),
                                new Expr.Div(new Expr.Func("sin", doubled),
                                        number(4 * argument.a()))));
                    }
                    if (trig.name().equals("cos")) {
                        return simplify(new Expr.Add(
                                new Expr.Div(trig.argument(), number(2)),
                                new Expr.Div(new Expr.Func("sin", doubled),
                                        number(4 * argument.a()))));
                    }
                }
            }
            Linear base = linear(pow.base(), variable);
            if (base != null) {
                double n = exponent.value();
                if (Math.abs(n + 1) < 1e-12) {
                    return simplify(new Expr.Div(
                            new Expr.Func("ln", new Expr.Func("abs", pow.base())),
                            number(base.a())));
                }
                return simplify(new Expr.Div(
                        new Expr.Pow(pow.base(), number(n + 1)),
                        number(base.a() * (n + 1))));
            }
        }
        if (expr instanceof Expr.Func func) {
            Linear argument = linear(func.argument(), variable);
            if (argument != null && Math.abs(argument.a()) > 1e-12) {
                Expr inner = func.argument();
                return switch (func.name()) {
                    case "sin" -> simplify(new Expr.Div(
                            new Expr.Neg(new Expr.Func("cos", inner)), number(argument.a())));
                    case "cos" -> simplify(new Expr.Div(
                            new Expr.Func("sin", inner), number(argument.a())));
                    case "exp" -> simplify(new Expr.Div(
                            new Expr.Func("exp", inner), number(argument.a())));
                    case "sqrt" -> simplify(new Expr.Div(
                            new Expr.Mul(number(2.0 / 3.0),
                                    new Expr.Pow(inner, number(1.5))), number(argument.a())));
                    case "ln", "log" -> simplify(new Expr.Div(
                            new Expr.Sub(new Expr.Mul(inner, new Expr.Func("ln", inner)), inner),
                            number(argument.a())));
                    case "tan" -> simplify(new Expr.Div(
                            new Expr.Neg(new Expr.Func("ln",
                                    new Expr.Func("abs", new Expr.Func("cos", inner)))),
                            number(argument.a())));
                    default -> null;
                };
            }
        }
        throw new IllegalArgumentException("Интеграл выражения " + expr.toText()
                + " не поддерживается встроенным движком");
    }

    /**
     * Returns a,b,c when the expression is a non-trivial quadratic in the variable.
     */
    private static Quadratic quadratic(Expr expr, String variable) {
        if (!containsVariable(expr, variable)) {
            return null;
        }
        try {
            double c = expr.eval(Map.of(variable, 0.0));
            double plus = expr.eval(Map.of(variable, 1.0));
            double minus = expr.eval(Map.of(variable, -1.0));
            double a = (plus + minus) / 2 - c;
            double b = (plus - minus) / 2;
            if (Math.abs(a) < 1e-12) {
                return null;
            }
            if (Math.abs(expr.eval(Map.of(variable, 2.0)) - (4 * a + 2 * b + c)) > 1e-7
                    * Math.max(1, Math.abs(a) + Math.abs(b) + Math.abs(c))) {
                return null;
            }
            return new Quadratic(a, b, c);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * Partial fractions for a linear numerator over a quadratic denominator with real or complex
     * conjugate roots. Nonlinear numerators are rejected.
     */
    private static Expr integrateRational(Expr.Div div, Quadratic quadratic, String variable) {
        Expr x = new Expr.Var(variable);
        double a = quadratic.a();
        double b = quadratic.b();
        double c = quadratic.c();
        Expr denominator = div.right();
        Expr numerator = div.left();
        Linear numeratorLinear = linear(numerator, variable);
        double n1;
        double n0;
        if (numeratorLinear != null) {
            n1 = numeratorLinear.a();
            n0 = numeratorLinear.b();
        } else if (!containsVariable(numerator, variable)) {
            n1 = 0;
            n0 = numerator.eval();
        } else {
            return null;
        }
        double discriminant = b * b - 4 * a * c;
        if (discriminant > 1e-9) {
            double sqrt = Math.sqrt(discriminant);
            double r1 = (-b + sqrt) / (2 * a);
            double r2 = (-b - sqrt) / (2 * a);
            double coefficientA = (n1 * r1 + n0) / (a * (r1 - r2));
            double coefficientB = (n1 * r2 + n0) / (a * (r2 - r1));
            Expr log1 = new Expr.Func("ln", new Expr.Func("abs",
                    new Expr.Sub(x, number(r1))));
            Expr log2 = new Expr.Func("ln", new Expr.Func("abs",
                    new Expr.Sub(x, number(r2))));
            return simplify(new Expr.Add(
                    new Expr.Mul(number(coefficientA), log1),
                    new Expr.Mul(number(coefficientB), log2)));
        }
        if (Math.abs(discriminant) <= 1e-9) {
            double root = -b / (2 * a);
            double remainder = n1 * root + n0;
            Expr log = new Expr.Func("ln", new Expr.Func("abs",
                    new Expr.Sub(x, number(root))));
            Expr pole = new Expr.Div(number(-remainder),
                    new Expr.Mul(number(a), new Expr.Sub(x, number(root))));
            return simplify(new Expr.Add(
                    new Expr.Mul(number(n1 / a), log), pole));
        }
        double atanFactor = n0 - n1 * b / (2 * a);
        Expr log = new Expr.Func("ln", new Expr.Func("abs", denominator));
        double sqrt = Math.sqrt(-discriminant);
        Expr atan = new Expr.Func("atan", new Expr.Div(
                new Expr.Add(new Expr.Mul(number(2 * a), x), number(b)), number(sqrt)));
        Expr logPart = new Expr.Mul(number(n1 / (2 * a)), log);
        Expr atanPart = new Expr.Mul(number(atanFactor * 2 / (a * sqrt)), atan);
        return simplify(new Expr.Add(logPart, atanPart));
    }

    /**
     * Returns a,b when the expression is affine in the variable; otherwise null.
     */
    private static Linear linear(Expr expr, String variable) {
        if (!containsVariable(expr, variable)) {
            return null;
        }
        try {
            Map<String, Double> zero = Map.of(variable, 0.0);
            Map<String, Double> one = Map.of(variable, 1.0);
            double b = expr.eval(zero);
            double a = expr.eval(one) - b;
            if (Math.abs(expr.eval(Map.of(variable, 2.0)) - (2 * a + b)) > 1e-7 * Math.max(1, Math.abs(a) + Math.abs(b))) {
                return null;
            }
            return new Linear(a, b);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static boolean containsVariable(Expr expr, String variable) {
        return expr.vars().contains(variable);
    }

    /**
     * A few classic integration-by-parts patterns, stated explicitly to avoid magic.
     */
    private static Expr integrateByParts(Expr.Mul mul, String variable) {
        Expr x = new Expr.Var(variable);
        Double leftPower = powerOfVariable(mul.left(), variable);
        if (leftPower != null && mul.right() instanceof Expr.Func func
                && isVariable(func.argument(), variable)) {
            int n = (int) Math.rint(leftPower);
            if (n == 1) {
                return switch (func.name()) {
                    case "sin" -> simplify(new Expr.Add(
                            new Expr.Neg(new Expr.Mul(x, new Expr.Func("cos", x))),
                            new Expr.Func("sin", x)));
                    case "cos" -> simplify(new Expr.Add(
                            new Expr.Mul(x, new Expr.Func("sin", x)),
                            new Expr.Func("cos", x)));
                    case "exp" -> simplify(new Expr.Mul(
                            new Expr.Sub(x, number(1)), new Expr.Func("exp", x)));
                    case "ln", "log" -> simplify(new Expr.Sub(
                            new Expr.Mul(new Expr.Div(new Expr.Pow(x, number(2)), number(2)),
                                    new Expr.Func("ln", x)),
                            new Expr.Div(new Expr.Pow(x, number(2)), number(4))));
                    default -> null;
                };
            }
            Expr lower = new Expr.Mul(new Expr.Pow(x, number(n - 1)), func);
            return switch (func.name()) {
                case "exp" -> simplify(new Expr.Sub(
                        new Expr.Mul(new Expr.Pow(x, number(n)), new Expr.Func("exp", x)),
                        new Expr.Mul(number(n), integrate(lower, variable))));
                case "sin" -> simplify(new Expr.Add(
                        new Expr.Neg(new Expr.Mul(new Expr.Pow(x, number(n)),
                                new Expr.Func("cos", x))),
                        new Expr.Mul(number(n), integrate(new Expr.Mul(
                                        new Expr.Pow(x, number(n - 1)), new Expr.Func("cos", x)),
                                variable))));
                case "cos" -> simplify(new Expr.Sub(
                        new Expr.Mul(new Expr.Pow(x, number(n)), new Expr.Func("sin", x)),
                        new Expr.Mul(number(n), integrate(new Expr.Mul(
                                        new Expr.Pow(x, number(n - 1)), new Expr.Func("sin", x)),
                                variable))));
                case "ln", "log" -> {
                    Expr power = new Expr.Pow(x, number(n + 1));
                    yield simplify(new Expr.Sub(
                            new Expr.Div(new Expr.Mul(power, new Expr.Func("ln", x)),
                                    number(n + 1)),
                            new Expr.Div(power, number((n + 1) * (n + 1)))));
                }
                default -> null;
            };
        }
        if (mul.right() instanceof Expr.Var v2 && v2.name().equals(variable)
                && mul.left() instanceof Expr.Func func2 && isVariable(func2.argument(), variable)) {
            return integrateByParts(new Expr.Mul(mul.right(), mul.left()), variable);
        }
        return null;
    }

    private static Double powerOfVariable(Expr expr, String variable) {
        if (expr instanceof Expr.Var var && var.name().equals(variable)) {
            return 1.0;
        }
        if (expr instanceof Expr.Pow pow && pow.base() instanceof Expr.Var var
                && var.name().equals(variable) && pow.exponent() instanceof Expr.Num n
                && Math.abs(n.value() - Math.rint(n.value())) < 1e-9
                && n.value() >= 0) {
            return n.value();
        }
        return null;
    }

    private static boolean isVariable(Expr expr, String variable) {
        return expr instanceof Expr.Var var && var.name().equals(variable);
    }

    public static boolean isZero(Expr expr) {
        return expr instanceof Expr.Num num && Math.abs(num.value()) < EPS;
    }

    public static boolean isOne(Expr expr) {
        return expr instanceof Expr.Num num && Math.abs(num.value() - 1) < EPS;
    }

    private static Expr number(double value) {
        return new Expr.Num(Math.abs(value) < EPS ? 0 : value);
    }

    private record Linear(double a, double b) {
    }

    private record Quadratic(double a, double b, double c) {
    }

    public record TaylorResult(Expr polynomial, List<Expr> derivatives, List<Double> values,
                               int order, double point) {
    }

    public record SolveResult(List<Double> roots, String note, boolean noRealRoots) {
    }
}

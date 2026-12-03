package org.example.interviewlab.math.engine;

import org.example.interviewlab.math.core.Expr;
import org.example.interviewlab.math.core.Symbolic;

/**
 * Always-available engine backed by the local expression and numeric core.
 */
public final class BuiltInMathEngine implements MathEngine {

    @Override
    public String getName() {
        return "Built-in (Java)";
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public MathCapabilities getCapabilities() {
        return new MathCapabilities(true, true, true, true, false);
    }

    @Override
    public MathResult evaluate(MathRequest request) {
        try {
            String operation = request.operation() == null ? "" : request.operation();
            String expression = request.expression() == null ? "" : request.expression();
            return switch (operation) {
                case "evaluate" -> {
                    Expr expr = Expr.parse(expression);
                    yield MathResult.ok("Значение", Double.toString(expr.eval()), false);
                }
                case "simplify" -> MathResult.ok("Упрощение",
                        Symbolic.simplify(Expr.parse(expression)).toText(), true);
                case "expand" -> MathResult.ok("Раскрытие",
                        Symbolic.expand(Expr.parse(expression)).toText(), true);
                case "derivative" -> {
                    String variable = request.parameter("variable", "x");
                    yield MathResult.ok("Производная",
                            Symbolic.derivative(Expr.parse(expression), variable).toText(), true);
                }
                case "integral" -> {
                    String variable = request.parameter("variable", "x");
                    yield MathResult.ok("Первообразная",
                            Symbolic.integrate(Expr.parse(expression), variable).toText(), true);
                }
                case "taylor" -> {
                    String variable = request.parameter("variable", "x");
                    double point = Double.parseDouble(request.parameter("point", "0"));
                    int order = Integer.parseInt(request.parameter("order", "5"));
                    Symbolic.TaylorResult taylor = Symbolic.taylor(
                            Expr.parse(expression), variable, point, order);
                    yield MathResult.ok("Полином Тейлора", taylor.polynomial().toText(), false);
                }
                case "solve" -> {
                    String variable = request.parameter("variable", "x");
                    Symbolic.SolveResult solved = Symbolic.solve(expression, variable);
                    yield new MathResult("Решение", solved.roots().toString(), false,
                            !solved.noRealRoots(), solved.note());
                }
                default -> MathResult.error("Встроенный движок не поддерживает операцию " + operation);
            };
        } catch (RuntimeException e) {
            return MathResult.error(e.getMessage());
        }
    }
}

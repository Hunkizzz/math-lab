package org.example.interviewlab.math.core;

import java.util.Map;

/**
 * Complex evaluation of the educational expression AST.
 */
public final class ComplexEval {

    private ComplexEval() {
    }

    public static Complex eval(Expr expr, Map<String, Complex> variables) {
        if (expr instanceof Expr.Num num) {
            return new Complex(num.value(), 0);
        }
        if (expr instanceof Expr.Var var) {
            Complex value = variables.get(var.name());
            if (value == null) {
                throw new IllegalArgumentException("Нет комплексного значения " + var.name());
            }
            return value;
        }
        if (expr instanceof Expr.Neg neg) {
            return eval(neg.value(), variables).negate();
        }
        if (expr instanceof Expr.Add add) {
            return eval(add.left(), variables).add(eval(add.right(), variables));
        }
        if (expr instanceof Expr.Sub sub) {
            return eval(sub.left(), variables).subtract(eval(sub.right(), variables));
        }
        if (expr instanceof Expr.Mul mul) {
            return eval(mul.left(), variables).multiply(eval(mul.right(), variables));
        }
        if (expr instanceof Expr.Div div) {
            return eval(div.left(), variables).divide(eval(div.right(), variables));
        }
        if (expr instanceof Expr.Pow pow) {
            return power(eval(pow.base(), variables), eval(pow.exponent(), variables));
        }
        if (expr instanceof Expr.Func func) {
            Complex argument = eval(func.argument(), variables);
            return switch (func.name()) {
                case "exp" -> exp(argument);
                case "ln", "log" -> log(argument);
                case "sqrt" -> exp(log(argument).multiply(new Complex(0.5, 0)));
                case "sin" -> new Complex(
                        Math.sin(argument.re()) * Math.cosh(argument.im()),
                        Math.cos(argument.re()) * Math.sinh(argument.im()));
                case "cos" -> new Complex(
                        Math.cos(argument.re()) * Math.cosh(argument.im()),
                        -Math.sin(argument.re()) * Math.sinh(argument.im()));
                case "abs" -> new Complex(argument.abs(), 0);
                case "atan" -> new Complex(Math.atan2(argument.im(), argument.re()), 0);
                case "tan" -> {
                    Complex sin = new Complex(Math.sin(argument.re()) * Math.cosh(argument.im()),
                            Math.cos(argument.re()) * Math.sinh(argument.im()));
                    Complex cos = new Complex(Math.cos(argument.re()) * Math.cosh(argument.im()),
                            -Math.sin(argument.re()) * Math.sinh(argument.im()));
                    yield sin.divide(cos);
                }
                default -> throw new IllegalArgumentException("Нет комплексной функции " + func.name());
            };
        }
        throw new IllegalArgumentException("Неподдерживаемое выражение: " + expr);
    }

    private static Complex exp(Complex value) {
        double magnitude = Math.exp(value.re());
        return new Complex(magnitude * Math.cos(value.im()), magnitude * Math.sin(value.im()));
    }

    private static Complex log(Complex value) {
        return new Complex(Math.log(value.abs()), value.arg());
    }

    private static Complex power(Complex base, Complex exponent) {
        if (Math.abs(exponent.im()) < 1e-12
                && Math.abs(exponent.re() - Math.rint(exponent.re())) < 1e-12
                && Math.abs(exponent.re()) <= 20) {
            int n = (int) Math.rint(exponent.re());
            if (n == 0) {
                return Complex.ONE;
            }
            if (n < 0) {
                return Complex.ONE.divide(power(base, new Complex(-n, 0)));
            }
            Complex result = Complex.ONE;
            for (int i = 0; i < n; i++) {
                result = result.multiply(base);
            }
            return result;
        }
        return exp(log(base).multiply(exponent));
    }
}

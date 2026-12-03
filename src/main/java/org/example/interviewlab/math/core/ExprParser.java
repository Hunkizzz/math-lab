package org.example.interviewlab.math.core;

/**
 * Recursive-descent parser for the educational expression subset.
 */
public final class ExprParser {

    private final String source;
    private int position;

    private ExprParser(String source) {
        this.source = source == null ? "" : source;
    }

    public static Expr parse(String source) {
        ExprParser parser = new ExprParser(source);
        Expr result = parser.expr();
        parser.skipSpaces();
        if (!parser.atEnd()) {
            throw new IllegalArgumentException("Лишний символ в позиции " + (parser.position + 1)
                    + ": " + parser.source.substring(parser.position));
        }
        return result;
    }

    private Expr expr() {
        Expr left = term();
        while (true) {
            skipSpaces();
            if (match('+')) {
                left = new Expr.Add(left, term());
            } else if (match('-') || match('−')) {
                left = new Expr.Sub(left, term());
            } else {
                return left;
            }
        }
    }

    private Expr term() {
        Expr left = unary();
        while (true) {
            skipSpaces();
            if (match('*') || match('·') || match('×')) {
                if (match('*')) {
                    left = new Expr.Pow(left, unary());
                } else {
                    left = new Expr.Mul(left, unary());
                }
            } else if (match('/')) {
                left = new Expr.Div(left, unary());
            } else {
                return left;
            }
        }
    }

    private Expr unary() {
        skipSpaces();
        if (match('-')) {
            return new Expr.Neg(unary());
        }
        if (match('+')) {
            return unary();
        }
        return power();
    }

    private Expr power() {
        Expr base = primary();
        skipSpaces();
        if (match('^')) {
            return new Expr.Pow(base, unary());
        }
        return base;
    }

    private Expr primary() {
        skipSpaces();
        if (match('(')) {
            Expr inside = expr();
            skipSpaces();
            if (!match(')')) {
                throw error("Ожидалась закрывающая скобка");
            }
            return inside;
        }
        if (atEnd()) {
            throw error("Неожиданный конец выражения");
        }
        char ch = source.charAt(position);
        if (Character.isDigit(ch) || ch == '.') {
            return number();
        }
        if (Character.isLetter(ch)) {
            String name = identifier();
            skipSpaces();
            if (match('(')) {
                Expr argument = expr();
                skipSpaces();
                if (!match(')')) {
                    throw error("Ожидалась ')' после аргумента " + name);
                }
                return new Expr.Func(name, argument);
            }
            return switch (name) {
                case "pi", "PI", "π" -> new Expr.Num(Math.PI);
                case "e", "E" -> new Expr.Num(Math.E);
                default -> new Expr.Var(name);
            };
        }
        throw error("Неожиданный символ '" + ch + "'");
    }

    private Expr number() {
        int start = position;
        boolean dot = false;
        while (!atEnd()) {
            char ch = source.charAt(position);
            if (Character.isDigit(ch)) {
                position++;
            } else if (ch == '.' && !dot) {
                dot = true;
                position++;
            } else {
                break;
            }
        }
        String text = source.substring(start, position);
        try {
            return new Expr.Num(Double.parseDouble(text));
        } catch (NumberFormatException e) {
            throw error("Некорректное число " + text);
        }
    }

    private String identifier() {
        int start = position;
        while (!atEnd() && (Character.isLetter(source.charAt(position))
                || Character.isDigit(source.charAt(position)) || source.charAt(position) == '_')) {
            position++;
        }
        return source.substring(start, position);
    }

    private void skipSpaces() {
        while (!atEnd() && Character.isWhitespace(source.charAt(position))) {
            position++;
        }
    }

    private boolean match(char expected) {
        if (!atEnd() && source.charAt(position) == expected) {
            position++;
            return true;
        }
        return false;
    }

    private boolean atEnd() {
        return position >= source.length();
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message + " (позиция " + (position + 1) + ")");
    }
}

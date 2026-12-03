package org.example.interviewlab.math.core;

import java.util.*;

/**
 * Propositional logic parser and truth-table builder.
 */
public final class Logic {

    private Logic() {
    }

    public static TruthTable truthTable(String formula) {
        Node root = new Parser(formula).parse();
        Set<String> variables = new LinkedHashSet<>();
        root.collect(variables);
        List<String> names = new ArrayList<>(variables);
        List<Row> rows = new ArrayList<>();
        int combinations = 1 << names.size();
        for (int mask = 0; mask < combinations; mask++) {
            Map<String, Boolean> values = new LinkedHashMap<>();
            for (int i = 0; i < names.size(); i++) {
                values.put(names.get(i), (mask & (1 << (names.size() - 1 - i))) != 0);
            }
            rows.add(new Row(values, root.eval(values), mask == 0));
        }
        return new TruthTable(names, rows);
    }

    public static boolean equivalent(String left, String right) {
        Node a = new Parser(left).parse();
        Node b = new Parser(right).parse();
        Set<String> variables = new LinkedHashSet<>();
        a.collect(variables);
        b.collect(variables);
        List<String> names = new ArrayList<>(variables);
        for (int mask = 0; mask < (1 << names.size()); mask++) {
            Map<String, Boolean> values = new LinkedHashMap<>();
            for (int i = 0; i < names.size(); i++) {
                values.put(names.get(i), (mask & (1 << (names.size() - 1 - i))) != 0);
            }
            if (a.eval(values) != b.eval(values)) {
                return false;
            }
        }
        return true;
    }

    private sealed interface Node permits Variable, Constant, Not, And, Or, Implies, Iff {
        boolean eval(Map<String, Boolean> values);

        void collect(Set<String> variables);
    }

    public record Row(Map<String, Boolean> values, boolean result, boolean first) {
    }

    public record TruthTable(List<String> variables, List<Row> rows) {
        public boolean tautology() {
            return rows.stream().allMatch(Row::result);
        }

        public boolean contradiction() {
            return rows.stream().noneMatch(Row::result);
        }

        public boolean satisfiable() {
            return rows.stream().anyMatch(Row::result);
        }
    }

    private record Variable(String name) implements Node {
        @Override
        public boolean eval(Map<String, Boolean> values) {
            Boolean value = values.get(name);
            if (value == null) {
                throw new IllegalArgumentException("Нет значения переменной " + name);
            }
            return value;
        }

        @Override
        public void collect(Set<String> variables) {
            variables.add(name);
        }
    }

    private record Constant(boolean value) implements Node {
        @Override
        public boolean eval(Map<String, Boolean> values) {
            return value;
        }

        @Override
        public void collect(Set<String> variables) {
        }
    }

    private record Not(Node value) implements Node {
        @Override
        public boolean eval(Map<String, Boolean> values) {
            return !value.eval(values);
        }

        @Override
        public void collect(Set<String> variables) {
            value.collect(variables);
        }
    }

    private record And(Node left, Node right) implements Node {
        @Override
        public boolean eval(Map<String, Boolean> values) {
            return left.eval(values) && right.eval(values);
        }

        @Override
        public void collect(Set<String> variables) {
            left.collect(variables);
            right.collect(variables);
        }
    }

    private record Or(Node left, Node right) implements Node {
        @Override
        public boolean eval(Map<String, Boolean> values) {
            return left.eval(values) || right.eval(values);
        }

        @Override
        public void collect(Set<String> variables) {
            left.collect(variables);
            right.collect(variables);
        }
    }

    private record Implies(Node left, Node right) implements Node {
        @Override
        public boolean eval(Map<String, Boolean> values) {
            return !left.eval(values) || right.eval(values);
        }

        @Override
        public void collect(Set<String> variables) {
            left.collect(variables);
            right.collect(variables);
        }
    }

    private record Iff(Node left, Node right) implements Node {
        @Override
        public boolean eval(Map<String, Boolean> values) {
            return left.eval(values) == right.eval(values);
        }

        @Override
        public void collect(Set<String> variables) {
            left.collect(variables);
            right.collect(variables);
        }
    }

    private static final class Parser {
        private final String source;
        private int position;

        private Parser(String source) {
            this.source = source == null ? "" : source;
        }

        private Node parse() {
            Node node = iff();
            skip();
            if (position < source.length()) {
                throw new IllegalArgumentException("Лишний символ: " + source.substring(position));
            }
            return node;
        }

        private Node iff() {
            Node left = implies();
            while (true) {
                skip();
                if (match("<->") || match("<=>")) {
                    left = new Iff(left, implies());
                } else {
                    return left;
                }
            }
        }

        private Node implies() {
            Node left = or();
            skip();
            if (match("->") || match("=>")) {
                return new Implies(left, implies());
            }
            return left;
        }

        private Node or() {
            Node left = and();
            while (true) {
                skip();
                if (match("||") || match("|")) {
                    left = new Or(left, and());
                } else {
                    return left;
                }
            }
        }

        private Node and() {
            Node left = not();
            while (true) {
                skip();
                if (match("&&") || match("&")) {
                    left = new And(left, not());
                } else {
                    return left;
                }
            }
        }

        private Node not() {
            skip();
            if (match("!") || match("¬")) {
                return new Not(not());
            }
            if (match("(")) {
                Node inside = iff();
                skip();
                if (!match(")")) {
                    throw new IllegalArgumentException("Ожидалась ')'");
                }
                return inside;
            }
            String name = identifier();
            if (name.equalsIgnoreCase("true") || name.equals("1")) {
                return new Constant(true);
            }
            if (name.equalsIgnoreCase("false") || name.equals("0")) {
                return new Constant(false);
            }
            return new Variable(name);
        }

        private String identifier() {
            skip();
            int start = position;
            while (position < source.length()
                    && (Character.isLetterOrDigit(source.charAt(position)) || source.charAt(position) == '_')) {
                position++;
            }
            if (start == position) {
                throw new IllegalArgumentException("Ожидалась переменная в позиции " + (position + 1));
            }
            return source.substring(start, position);
        }

        private boolean match(String token) {
            skip();
            if (source.startsWith(token, position)) {
                position += token.length();
                return true;
            }
            return false;
        }

        private void skip() {
            while (position < source.length() && Character.isWhitespace(source.charAt(position))) {
                position++;
            }
        }
    }
}

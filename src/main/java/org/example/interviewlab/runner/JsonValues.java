package org.example.interviewlab.runner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.NullNode;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * JSON ⇄ Java conversions and result comparison used by both runner modes.
 */
final class JsonValues {

    private JsonValues() {
    }

    static Object toParam(Class<?> type, JsonNode node, ClassLoader loader) throws Exception {
        if (type == int.class) {
            return node.asInt();
        }
        if (type == long.class) {
            return node.asLong();
        }
        if (type == double.class) {
            return node.asDouble();
        }
        if (type == boolean.class) {
            return node.asBoolean();
        }
        if (type == String.class) {
            return node.isNull() ? null : node.asText();
        }
        if (type == int[].class) {
            return toIntArray(node);
        }
        if (type == int[][].class) {
            int[][] result = new int[node.size()][];
            for (int i = 0; i < node.size(); i++) {
                result[i] = toIntArray(node.get(i));
            }
            return result;
        }
        if (type == String[].class) {
            String[] result = new String[node.size()];
            for (int i = 0; i < node.size(); i++) {
                result[i] = node.get(i).asText();
            }
            return result;
        }
        if (type == char[].class) {
            return node.asText().toCharArray();
        }
        if (type.getName().equals("ListNode")) {
            return buildList(node, loader);
        }
        if (type.getName().equals("TreeNode")) {
            return buildTree(node, loader);
        }
        throw new IllegalArgumentException("Unsupported parameter type: " + type.getName());
    }

    private static int[] toIntArray(JsonNode node) {
        if (!node.isArray()) {
            return new int[]{node.asInt()};
        }
        int[] result = new int[node.size()];
        for (int i = 0; i < node.size(); i++) {
            result[i] = node.get(i).asInt();
        }
        return result;
    }

    private static Object buildList(JsonNode node, ClassLoader loader) throws Exception {
        Class<?> listNode = Class.forName("ListNode", true, loader);
        Field nextField = listNode.getField("next");
        Field valField = listNode.getField("val");
        Object head = null;
        Object tail = null;
        if (node != null && node.isArray()) {
            for (JsonNode value : node) {
                Object created = listNode.getConstructor(int.class).newInstance(value.asInt());
                if (head == null) {
                    head = created;
                } else {
                    nextField.set(tail, created);
                }
                tail = created;
            }
        }
        return head;
    }

    private static Object buildTree(JsonNode node, ClassLoader loader) throws Exception {
        Class<?> treeNode = Class.forName("TreeNode", true, loader);
        Field leftField = treeNode.getField("left");
        Field rightField = treeNode.getField("right");
        if (node == null || !node.isArray() || node.size() == 0 || node.get(0).isNull()) {
            return null;
        }
        Constructor<?> constructor = treeNode.getConstructor(int.class);
        Object root = constructor.newInstance(node.get(0).asInt());
        Deque<Object> queue = new ArrayDeque<>();
        queue.add(root);
        int index = 1;
        while (!queue.isEmpty() && index < node.size()) {
            Object parent = queue.poll();
            if (index < node.size() && !node.get(index).isNull()) {
                Object left = constructor.newInstance(node.get(index).asInt());
                leftField.set(parent, left);
                queue.add(left);
            }
            index++;
            if (index < node.size() && !node.get(index).isNull()) {
                Object right = constructor.newInstance(node.get(index).asInt());
                rightField.set(parent, right);
                queue.add(right);
            }
            index++;
        }
        return root;
    }

    static JsonNode fromResult(Object value, String returnType, ObjectMapper mapper) throws Exception {
        JsonNodeFactory factory = mapper.getNodeFactory();
        // ListNode / TreeNode handle null themselves: an empty structure serialises as [].
        if ("ListNode".equals(returnType)) {
            ArrayNode array = factory.arrayNode();
            if (value == null) {
                return array;
            }
            Object node = value;
            Class<?> type = value.getClass();
            Field next = type.getField("next");
            Field val = type.getField("val");
            int guard = 0;
            while (node != null && guard++ < 10_000) {
                array.add((Integer) val.get(node));
                node = next.get(node);
            }
            return array;
        }
        if ("TreeNode".equals(returnType)) {
            return treeToJson(value, mapper);
        }
        if ("void".equals(returnType) || value == null) {
            return NullNode.getInstance();
        }
        if (value instanceof int[] ints) {
            ArrayNode array = factory.arrayNode();
            for (int number : ints) {
                array.add(number);
            }
            return array;
        }
        if (value instanceof int[][] matrix) {
            ArrayNode array = factory.arrayNode();
            for (int[] row : matrix) {
                ArrayNode rowNode = factory.arrayNode();
                for (int number : row) {
                    rowNode.add(number);
                }
                array.add(rowNode);
            }
            return array;
        }
        if (value instanceof char[] chars) {
            return factory.textNode(new String(chars));
        }
        if (value instanceof java.util.Collection<?> collection) {
            ArrayNode array = factory.arrayNode();
            for (Object element : collection) {
                if (element == null) {
                    array.addNull();
                } else if (element instanceof Integer || element instanceof Long
                        || element instanceof Short || element instanceof Byte) {
                    array.add(((Number) element).longValue());
                } else if (element instanceof Number number) {
                    array.add(number.doubleValue());
                } else if (element instanceof Boolean bool) {
                    array.add(bool);
                } else {
                    array.add(String.valueOf(element));
                }
            }
            return array;
        }
        if (value instanceof Object[] objects) {
            ArrayNode array = factory.arrayNode();
            for (Object object : objects) {
                array.add(String.valueOf(object));
            }
            return array;
        }
        if (value instanceof Boolean bool) {
            return factory.booleanNode(bool);
        }
        if (value instanceof Double number) {
            return factory.numberNode(number);
        }
        if (value instanceof Float number) {
            return factory.numberNode(number);
        }
        if (value instanceof Number number) {
            return factory.numberNode(number.longValue());
        }
        return factory.textNode(String.valueOf(value));
    }

    private static JsonNode treeToJson(Object root, ObjectMapper mapper) throws Exception {
        JsonNodeFactory factory = mapper.getNodeFactory();
        ArrayNode array = factory.arrayNode();
        if (root == null) {
            return array;
        }
        Class<?> type = root.getClass();
        Field left = type.getField("left");
        Field right = type.getField("right");
        Field val = type.getField("val");
        // LinkedList allows null elements; ArrayDeque does not, and a missing child is a real
        // value in the level-order encoding.
        java.util.Deque<Object> queue = new java.util.LinkedList<>();
        queue.add(root);
        while (!queue.isEmpty()) {
            Object node = queue.poll();
            if (node == null) {
                array.addNull();
                continue;
            }
            array.add((Integer) val.get(node));
            queue.add(left.get(node));
            queue.add(right.get(node));
        }
        int end = array.size();
        while (end > 0 && array.get(end - 1).isNull()) {
            end--;
        }
        ArrayNode trimmed = factory.arrayNode();
        for (int i = 0; i < end; i++) {
            trimmed.add(array.get(i));
        }
        return trimmed;
    }

    /**
     * Structural comparison with multiset semantics for unordered arrays.
     */
    static boolean matches(JsonNode expected, JsonNode actual, boolean unordered) {
        if (unordered && expected.isArray() && actual.isArray()) {
            if (expected.size() != actual.size()) {
                return false;
            }
            List<String> left = canonical(expected);
            List<String> right = canonical(actual);
            left.sort(String::compareTo);
            right.sort(String::compareTo);
            return left.equals(right);
        }
        return deepEquals(expected, actual);
    }

    private static List<String> canonical(JsonNode array) {
        List<String> values = new ArrayList<>();
        array.forEach(element -> values.add(element.toString()));
        return values;
    }

    private static boolean deepEquals(JsonNode a, JsonNode b) {
        if (a == null || b == null) {
            return a == b;
        }
        if (a.isNumber() && b.isNumber()) {
            if (a.isIntegralNumber() && b.isIntegralNumber()) {
                return a.longValue() == b.longValue();
            }
            return Math.abs(a.doubleValue() - b.doubleValue()) < 1e-9;
        }
        if (a.isArray() && b.isArray()) {
            if (a.size() != b.size()) {
                return false;
            }
            for (int i = 0; i < a.size(); i++) {
                if (!deepEquals(a.get(i), b.get(i))) {
                    return false;
                }
            }
            return true;
        }
        if (a.isObject() && b.isObject()) {
            if (a.size() != b.size()) {
                return false;
            }
            var fields = a.fieldNames();
            while (fields.hasNext()) {
                String field = fields.next();
                if (!b.has(field) || !deepEquals(a.get(field), b.get(field))) {
                    return false;
                }
            }
            return true;
        }
        return a.equals(b);
    }
}

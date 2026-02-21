package net.datafaker.transformations;

import net.datafaker.sequence.FakeSequence;

import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.StringJoiner;

public class JsonTransformer<IN> implements Transformer<IN, CharSequence> {

    private static final char[] WRAPPERS = "[]".toCharArray();
    private final boolean commaBetweenObjects;

    private JsonTransformer(boolean commaBetweenObjects) {
        this.commaBetweenObjects = commaBetweenObjects;
    }

    public static <IN> JsonTransformer.JsonTransformerBuilder<IN> builder() {
        return new JsonTransformer.JsonTransformerBuilder<>();
    }

    @Override
    public String apply(IN input, Schema<IN, ?> schema) {
        Field<?, ?>[] fields = schema.getFields();
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        for (int i = 0; i < fields.length; i++) {
            value2String(fields[i].getName(), sb);
            sb.append(": ");
            if (fields[i] instanceof CompositeField) {
                sb.append(apply(input, (CompositeField) fields[i], i));
            } else {
                applyValue(input, sb, ((SimpleField) fields[i]).transform(input));
            }
            if (i < fields.length - 1) {
                sb.append(", ");
            }
        }
        sb.append("}");
        return sb.toString();
    }

    @Override
    public String generate(Iterable<IN> input, Schema<IN, ?> schema) {
        if (input instanceof FakeSequence<?> fakeSequence && fakeSequence.isInfinite()) {
            throw new IllegalArgumentException("The sequence should be finite of size: " + fakeSequence);
        }

        StringJoiner data = new StringJoiner(LINE_SEPARATOR);
        Iterator<IN> iterator = input.iterator();
        while (iterator.hasNext()) {
            data.add(apply(iterator.next(), schema) + (commaBetweenObjects && iterator.hasNext() ? "," : ""));
        }

        return data.length() > 1 ? WRAPPERS[0] + LINE_SEPARATOR + data + LINE_SEPARATOR + WRAPPERS[1] : data.toString();
    }

    @Override
    public String generate(Schema<IN, ?> schema, int limit) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < limit; i++) {
            sb.append(apply(null, schema, i));
            if (commaBetweenObjects && i < limit - 1) {
                sb.append(",").append(LINE_SEPARATOR);
            }
        }

        return limit > 1 ? WRAPPERS[0] + LINE_SEPARATOR + sb + LINE_SEPARATOR + WRAPPERS[1] : sb.toString();
    }

    @Override
    public String getStartStream(Schema<IN, ?> schema) {
        return "[";
    }

    @Override
    public String getEndStream() {
        return "]";
    }

    @Override
    public String getElementSeparator() {
        return ",";
    }

    private void applyValue(IN input, StringBuilder sb, Object value) {
        if (value instanceof Collection<?>) {
            sb.append(generate(input, (Collection) value));
        } else if (value != null && value.getClass().isArray()) {
            sb.append(generate(input, Arrays.asList((Object[]) value)));
        } else {
            value2String(value, sb);
        }
    }

    private String generate(IN input, Collection<Object> collection) {
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        int i = 0;
        for (Object value : collection) {
            if (i > 0) {
                sb.append(", ");
            }
            i++;
            if (value instanceof CompositeField<?, ?>) {
                sb.append(apply(input, (CompositeField) value));
            } else {
                applyValue(input, sb, value);
            }
        }
        sb.append("]");
        return sb.toString();
    }

    private static void value2String(Object value, StringBuilder sb) {
        JsonValueEncoder.appendEncoded(value, sb);
    }

    public static class JsonTransformerBuilder<IN> {

        private JsonTransformerBuilder() {
        }

        private boolean commaBetweenObjects = true;

        public JsonTransformerBuilder<IN> withCommaBetweenObjects(boolean commaBetweenObjects) {
            this.commaBetweenObjects = commaBetweenObjects;
            return this;
        }

        public JsonTransformer<IN> build() {
            return new JsonTransformer<>(commaBetweenObjects);
        }
    }
}

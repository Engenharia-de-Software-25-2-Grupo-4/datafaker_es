package net.datafaker.transformations.sql;

import net.datafaker.sequence.FakeSequence;
import net.datafaker.sequence.FakeStream;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

final class SqlInputCollector {
    private SqlInputCollector() {
    }

    static <IN> List<IN> collect(Iterable<IN> input) {
        if (input instanceof FakeSequence<?> fakeSequence && fakeSequence.isInfinite()) {
            throw new IllegalArgumentException("The sequence should be finite of size: " + input);
        }

        if (input instanceof FakeStream<IN> fakeStream) {
            Stream<IN> stream = fakeStream.get();
            return stream.toList();
        }
        if (input instanceof FakeSequence<?> fakeSequence) {
            return fakeSequence.get();
        }
        if (input instanceof List<IN> list) {
            return list;
        }

        List<IN> inputs = new ArrayList<>();
        for (IN o : input) {
            inputs.add(o);
        }
        return inputs;
    }
}

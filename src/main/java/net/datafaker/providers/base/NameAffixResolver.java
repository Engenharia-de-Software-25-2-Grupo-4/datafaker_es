package net.datafaker.providers.base;

import java.util.Collections;
import java.util.List;

final class NameAffixResolver {
    private NameAffixResolver() {
    }

    static List<String> safeStringList(Object maybeList) {
        if (!(maybeList instanceof List<?> list) || !list.stream().allMatch(String.class::isInstance)) {
            return Collections.emptyList();
        }
        return list.stream().map(String.class::cast).toList();
    }
}

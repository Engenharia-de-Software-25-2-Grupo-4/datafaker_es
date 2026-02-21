package net.datafaker.providers.base;

import java.util.Collection;
import java.util.List;

import static java.util.stream.Collectors.joining;

final class CompanyPhraseComposer {
    private CompanyPhraseComposer() {
    }

    static List<String> flatten(List<List<String>> groupedWords) {
        return groupedWords.stream().flatMap(Collection::stream).toList();
    }

    static String joinRandomFromEachList(BaseProviders faker, List<List<String>> listOfLists) {
        return listOfLists.stream()
            .map(list -> faker.options().nextElement(list))
            .collect(joining(" "));
    }
}

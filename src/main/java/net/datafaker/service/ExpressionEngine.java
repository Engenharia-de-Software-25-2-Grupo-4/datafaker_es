package net.datafaker.service;

import net.datafaker.providers.base.BaseFaker;
import net.datafaker.providers.base.ProviderRegistration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;
import java.util.stream.Collectors;

final class ExpressionEngine {
    private final FakeValuesService fakeValuesService;
    private final CacheManager cacheManager;

    ExpressionEngine(FakeValuesService fakeValuesService, CacheManager cacheManager) {
        this.fakeValuesService = fakeValuesService;
        this.cacheManager = cacheManager;
    }

    String resolve(String key, Object current, ProviderRegistration root, Supplier<String> exceptionMessage, FakerContext context) {
        String expression;
        if (root == null) {
            expression = cacheManager.key2Expression()
                .computeIfAbsent(context.getSingletonLocale(), (__) -> CacheManager.MAP_STRING_STRING_SUPPLIER.get())
                .computeIfAbsent(key, (__) -> fakeValuesService.safeFetch(key, context, null));
        } else {
            expression = fakeValuesService.safeFetch(key, context, null);
        }

        if (expression == null) {
            throw new RuntimeException(exceptionMessage.get());
        }

        return fakeValuesService.resolveExpressionInternal(expression, current, root, context);
    }

    String expression(String expression, BaseFaker faker, FakerContext context) {
        return fakeValuesService.resolveExpressionInternal(expression, null, faker, context);
    }

    String fileExpression(Path path, BaseFaker faker, FakerContext context) {
        try {
            return Files.readAllLines(path)
                .stream().map(t -> expression(t, faker, context))
                .collect(Collectors.joining(System.lineSeparator()));
        } catch (IOException e) {
            throw new RuntimeException("Failed to read \"%s\"".formatted(path), e);
        }
    }
}

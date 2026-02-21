package net.datafaker.providers.base;

import net.datafaker.idnumbers.IdNumberGenerator;

import java.lang.reflect.InvocationTargetException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

class IdNumberProviderRegistry {
    private final Map<Class<? extends IdNumberGenerator>, IdNumberGenerator> providers = new ConcurrentHashMap<>();
    private final Map<String, IdNumberGenerator> countryProviders = new ConcurrentHashMap<>();

    void registerCountryProvider(IdNumberGenerator generator) {
        countryProviders.put(generator.countryCode(), generator);
    }

    IdNumberGenerator byCountryCode(String countryCode) {
        return countryProviders.get(countryCode);
    }

    @SuppressWarnings("unchecked")
    <T extends IdNumberGenerator> T provider(Class<T> clazz) {
        return (T) providers.computeIfAbsent(clazz, this::create);
    }

    private <T extends IdNumberGenerator> T create(Class<T> clazz) {
        try {
            return clazz.getDeclaredConstructor().newInstance();
        } catch (InstantiationException | NoSuchMethodException | InvocationTargetException | IllegalAccessException e) {
            throw new RuntimeException("Failed to instantiate class " + clazz.getName(), e);
        }
    }
}

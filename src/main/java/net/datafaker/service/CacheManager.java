package net.datafaker.service;

import com.github.curiousoddman.rgxgen.RgxGen;
import net.datafaker.internal.helper.CopyOnWriteMap;
import net.datafaker.internal.helper.SingletonLocale;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

final class CacheManager {
    static final Supplier<Map<String, Object>> MAP_STRING_OBJECT_SUPPLIER = () -> new CopyOnWriteMap<>(WeakHashMap::new);
    static final Supplier<Map<String, String>> MAP_STRING_STRING_SUPPLIER = () -> new CopyOnWriteMap<>(WeakHashMap::new);

    private final Map<SingletonLocale, FakeValuesInterface> fakeValuesInterfaceMap = new CopyOnWriteMap<>(IdentityHashMap::new);
    private final CopyOnWriteMap<SingletonLocale, Map<String, String>> key2Expression = new CopyOnWriteMap<>(IdentityHashMap::new);
    private final CopyOnWriteMap<SingletonLocale, Map<String, Object>> key2FetchedObject = new CopyOnWriteMap<>(IdentityHashMap::new);
    private final Map<String, RgxGen> expression2generex = new CopyOnWriteMap<>(WeakHashMap::new);
    private final Map<String, String[]> splitKeyCache = new CopyOnWriteMap<>(WeakHashMap::new);

    Map<SingletonLocale, FakeValuesInterface> fakeValuesInterfaceMap() {
        return fakeValuesInterfaceMap;
    }

    CopyOnWriteMap<SingletonLocale, Map<String, String>> key2Expression() {
        return key2Expression;
    }

    CopyOnWriteMap<SingletonLocale, Map<String, Object>> key2FetchedObject() {
        return key2FetchedObject;
    }

    Map<String, RgxGen> expression2generex() {
        return expression2generex;
    }

    Map<String, String[]> splitKeyCache() {
        return splitKeyCache;
    }
}

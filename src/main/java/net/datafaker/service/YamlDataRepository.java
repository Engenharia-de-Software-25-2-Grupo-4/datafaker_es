package net.datafaker.service;

import net.datafaker.internal.helper.SingletonLocale;
import net.datafaker.internal.helper.WordUtils;

import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static java.util.Collections.emptyMap;
import static java.util.Locale.ROOT;
import static java.util.Objects.requireNonNull;
import static net.datafaker.internal.helper.JavaNames.toJavaNames;
import static net.datafaker.service.FakeValuesService.DEFAULT_LOCALE;

final class YamlDataRepository {
    private final CacheManager cacheManager;

    YamlDataRepository(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    void updateFakeValuesInterfaceMap(List<SingletonLocale> locales) {
        for (final SingletonLocale l : locales) {
            cacheManager.fakeValuesInterfaceMap().computeIfAbsent(l, this::getCachedFakeValue);
        }
    }

    private FakeValuesInterface getCachedFakeValue(SingletonLocale locale) {
        if (DEFAULT_LOCALE == locale) {
            return FakeValuesGrouping.getEnglishFakeValueGrouping();
        }
        return FakeValues.of(FakeValuesContext.of(locale.getLocale()));
    }

    void addPath(Locale locale, Path path) {
        requireNonNull(locale);
        if (path == null || Files.notExists(path) || Files.isDirectory(path) || !Files.isReadable(path)) {
            throw new IllegalArgumentException("Path should be an existing readable file: \"%s\"".formatted(path));
        }
        try {
            addUrl(locale, path.toUri().toURL());
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("Failed to read \"%s\"".formatted(path), e);
        }
    }

    void addUrl(Locale locale, URL url) {
        requireNonNull(locale);
        if (url == null) {
            throw new IllegalArgumentException("url should be an existing readable file");
        }
        final FakeValues fakeValues = FakeValues.of(FakeValuesContext.of(locale, url));
        final SingletonLocale sLocale = SingletonLocale.get(locale);
        cacheManager.fakeValuesInterfaceMap().merge(sLocale, fakeValues,
            (prevValue, newValue) -> {
                FakeValuesGrouping fvg = new FakeValuesGrouping();
                fvg.add(prevValue);
                fvg.add(newValue);
                return fvg;
            });
    }

    Object fetch(String key, FakerContext context) {
        List<?> valuesArray = null;
        final Object o = fetchObject(key, context);
        if (o instanceof List<?> list) {
            valuesArray = list;
            final int size = valuesArray.size();
            if (size == 0) {
                return null;
            }
            if (size == 1) {
                return valuesArray.get(0);
            }
        }
        return valuesArray == null ? null : valuesArray.get(context.getRandomService().nextInt(valuesArray.size()));
    }

    String fetchString(String key, FakerContext context) {
        return (String) fetch(key, context);
    }

    @SuppressWarnings("unchecked")
    String safeFetch(String key, FakerContext context, String defaultIfNull) {
        Object o = fetchObject(key, context);
        String str;
        if (o == null) {
            return defaultIfNull;
        }
        if (o instanceof List) {
            final List<String> values = (List<String>) o;
            final int size = values.size();
            return switch (size) {
                case 0 -> defaultIfNull;
                case 1 -> values.get(0);
                default -> values.get(context.getRandomService().nextInt(size));
            };
        } else if (isSlashDelimitedRegex(str = o.toString())) {
            return "#{regexify '%s'}".formatted(trimRegexSlashes(str));
        } else {
            return (String) o;
        }
    }

    @SuppressWarnings("unchecked")
    <T> T fetchObject(String key, FakerContext context) {
        Object result = null;
        final List<SingletonLocale> localeChain = context.getLocaleChain();
        final boolean hasMoreThanOneLocales = localeChain.size() > 1;
        for (SingletonLocale sLocale : localeChain) {
            if (sLocale == DEFAULT_LOCALE && hasMoreThanOneLocales) {
                continue;
            }
            Map<String, Object> stringObjectMap = cacheManager.key2FetchedObject().get(sLocale);
            if (stringObjectMap != null && (result = stringObjectMap.get(key)) != null) {
                return (T) result;
            }
        }

        String[] path = split(key);
        SingletonLocale local2Add = null;
        path[0] = path[0].toLowerCase(ROOT);
        for (SingletonLocale sLocale : localeChain) {
            Object currentValue = cacheManager.fakeValuesInterfaceMap().get(sLocale);
            for (int p = 0; currentValue != null && p < path.length; p++) {
                String currentPath = path[p];
                if (currentValue instanceof Map) {
                    currentValue = ((Map<?, ?>) currentValue).get(currentPath);
                } else {
                    currentValue = ((FakeValuesInterface) currentValue).get(currentPath);
                }
            }
            result = currentValue;
            if (result != null) {
                local2Add = sLocale;
                break;
            }
        }
        if (local2Add != null) {
            Object valueToCache = result;
            Object curResult = cacheManager.key2FetchedObject().getOrDefault(local2Add, emptyMap()).get(key);
            if (curResult != null) {
                return (T) result;
            }
            cacheManager.key2FetchedObject()
                .computeIfAbsent(local2Add, (__) -> CacheManager.MAP_STRING_OBJECT_SUPPLIER.get())
                .computeIfAbsent(key, (__) -> valueToCache);
        }
        if (result instanceof List list) {
            for (int i = 0; i < list.size(); i++) {
                Object item = list.get(i);
                if (!(item instanceof String itemStr)) {
                    break;
                }
                final int itemStrLength = itemStr.length();
                if (itemStrLength < 2) {
                    break;
                }
                int j = 0;
                StringBuilder sb = null;
                int start = 0;
                while (j < itemStrLength) {
                    char c;
                    while (j < itemStrLength - 2 && (itemStr.charAt(j) != '#' || itemStr.charAt(j + 1) != '{')) {
                        j++;
                    }
                    int startWord = j + 2;
                    boolean letterOrDigitOnly = true;
                    j = startWord;
                    while (j < itemStrLength && (c = itemStr.charAt(j)) != '}') {
                        letterOrDigitOnly &= Character.isLetter(c) || Character.isDigit(c) || c == '_';
                        j++;
                    }
                    if (start < itemStrLength && startWord < itemStrLength && letterOrDigitOnly) {
                        if (sb == null) {
                            sb = new StringBuilder();
                        }
                        sb.append(itemStr, start, startWord);
                        sb.append(WordUtils.capitalize(path[0])).append(".").append(toJavaNames(itemStr.substring(startWord, j), true)).append("}");
                        start = j + 1;
                    }
                }
                if (sb != null) {
                    if (start < itemStrLength) {
                        sb.append(itemStr, start, itemStrLength);
                    }
                    list.set(i, sb.toString());
                }
            }
        }
        return (T) result;
    }

    private String[] split(String string) {
        return cacheManager.splitKeyCache().computeIfAbsent(string, (__) -> {
            int size = 0;
            final char splitChar = '.';
            final int length = string.length();
            for (int i = 0; i < length; i++) {
                if (string.charAt(i) == splitChar) {
                    size++;
                }
            }

            String[] result = new String[size + 1];
            final char[] chars = string.toCharArray();
            int start = 0;
            int j = 0;
            for (int i = 0; i < length; i++) {
                if (string.charAt(i) == splitChar) {
                    if (i - start > 0) {
                        result[j++] = String.valueOf(chars, start, i - start);
                    }
                    start = i + 1;
                }
            }
            result[j] = String.valueOf(chars, start, chars.length - start);
            return result;
        });
    }

    private boolean isSlashDelimitedRegex(String expression) {
        return expression != null && expression.startsWith("/") && expression.endsWith("/");
    }

    private String trimRegexSlashes(String slashDelimitedRegex) {
        return slashDelimitedRegex.substring(1, slashDelimitedRegex.length() - 1);
    }
}

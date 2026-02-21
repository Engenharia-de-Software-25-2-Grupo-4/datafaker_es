package net.datafaker.service;

import com.github.curiousoddman.rgxgen.RgxGen;

import java.util.Map;

final class StringFormatter {
    private static final char[] DIGITS = "0123456789".toCharArray();
    private final CacheManager cacheManager;

    StringFormatter(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    String numerify(String numberString, FakerContext context) {
        return bothify(numberString, context, false, true, false);
    }

    String bothify(String string, FakerContext context) {
        return bothify(string, context, false);
    }

    String bothify(String input, FakerContext context, boolean isUpper) {
        return bothify(input, context, isUpper, true, true);
    }

    String letterify(String letterString, FakerContext context) {
        return letterify(letterString, context, false);
    }

    String letterify(String letterString, FakerContext context, boolean isUpper) {
        return bothify(letterString, context, isUpper, false, true);
    }

    String regexify(String regex, FakerContext context) {
        RgxGen rgxGen = cacheManager.expression2generex().computeIfAbsent(regex, (__) -> RgxGen.parse(regex));
        return rgxGen.generate(context.getRandomService().getRandomInternal());
    }

    String examplify(String example, FakerContext context) {
        if (example == null) {
            return null;
        }
        final char[] chars = example.toCharArray();

        for (int i = 0; i < chars.length; i++) {
            if (Character.isLetter(chars[i])) {
                chars[i] = letterify("?", context, Character.isUpperCase(chars[i])).charAt(0);
            } else if (Character.isDigit(chars[i])) {
                chars[i] = DIGITS[context.getRandomService().nextInt(10)];
            }
        }

        return String.valueOf(chars);
    }

    String templatify(String letterString, char char2replace, FakerContext context, String... options) {
        return templatify(letterString, Map.of(char2replace, options), context);
    }

    String templatify(String letterString, Map<Character, String[]> optionsMap, FakerContext context) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < letterString.length(); i++) {
            final char key = letterString.charAt(i);
            if (optionsMap.containsKey(key)) {
                final String[] options = optionsMap.get(key);
                if (options == null) {
                    throw new NullPointerException("Array with available options should be non null");
                }
                sb.append(options[context.getRandomService().nextInt(options.length)]);
            } else {
                sb.append(key);
            }
        }
        return sb.toString();
    }

    private String bothify(String input, FakerContext context, boolean isUpper, boolean numerify, boolean letterify) {
        final int baseChar = isUpper ? 'A' : 'a';
        boolean changed = false;
        final char[] res = input.toCharArray();
        RandomService randomService = context.getRandomService();
        for (int i = 0; i < res.length; i++) {
            switch (res[i]) {
                case '#' -> {
                    if (numerify) {
                        changed = true;
                        i += GenerationUtils.generateAndSetNumber(i, res, res[i], randomService) - 1;
                    }
                }
                case 'Ø' -> {
                    if (numerify) {
                        changed = true;
                        res[i] = DIGITS[randomService.nextInt(1, 9)];
                    }
                }
                case '?' -> {
                    if (letterify) {
                        changed = true;
                        res[i] = (char) (baseChar + randomService.nextInt(26));
                    }
                }
                default -> {
                }
            }
        }

        return changed ? String.valueOf(res) : input;
    }
}

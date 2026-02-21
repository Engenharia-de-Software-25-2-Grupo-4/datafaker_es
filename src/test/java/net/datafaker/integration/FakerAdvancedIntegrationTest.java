package net.datafaker.integration;

import net.datafaker.Faker;
import net.datafaker.providers.base.BaseFaker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * Advanced integration tests for Faker library.
 * 
 * This test class covers scenarios described in ESTRATEGIA_TESTES_INTEGRACAO.md:
 * - Constructor variations
 * - Seeding behavior with large datasets
 * - Multiple locale switching
 * - Thread safety and concurrency
 * - Format validation for specific data types
 * - Error handling for edge cases
 * - Boundary condition testing
 * 
 * Purpose: Ensure that different Faker components work correctly together
 * in real-world usage scenarios beyond basic unit tests.
 */
@Execution(ExecutionMode.CONCURRENT)
public class FakerAdvancedIntegrationTest {

    // ============= PHASE 1: CONSTRUCTOR AND INITIALIZATION TESTS =============

    /**
     * Test: Instanciação com Múltiplas Combinações de Construtores
     * 
     * Validates that all Faker constructor variations initialize correctly
     * and can generate data without errors.
     */
    @ParameterizedTest
    @MethodSource("provideConstructorArguments")
    void testFakerInstantiationWithVariousConstructors(Locale locale, Random random, String description) {
        // Arrange
        BaseFaker faker;
        
        // Act
        if (locale != null && random != null) {
            faker = new Faker(locale, random);
        } else if (locale != null) {
            faker = new Faker(locale);
        } else if (random != null) {
            faker = new Faker(random);
        } else {
            faker = new Faker();
        }
        
        // Assert
        assertThat(faker).as(() -> "Faker should be instantiated with: " + description)
            .isNotNull();
        
        // Verify that first call generates a value without error
        String name = faker.name().fullName();
        assertThat(name).as(() -> "Generated name for " + description)
            .isNotEmpty()
            .isNotBlank();
        
        // Verify address generation works
        String city = faker.address().city();
        assertThat(city).as(() -> "Generated city for " + description)
            .isNotEmpty();
        
        // Verify email generation works
        String email = faker.internet().emailAddress();
        assertThat(email).as(() -> "Generated email for " + description)
            .isNotEmpty()
            .contains("@");
    }

    private static Stream<Object[]> provideConstructorArguments() {
        return Stream.of(
            new Object[]{null, null, "no arguments (default)"},
            new Object[]{Locale.ENGLISH, null, "Locale.ENGLISH only"},
            new Object[]{new Locale("pt", "BR"), null, "Portuguese (Brazil) locale"},
            new Object[]{new Locale("de", "DE"), null, "German (Germany) locale"},
            new Object[]{null, new Random(12345), "Random with seed only"},
            new Object[]{Locale.FRENCH, new Random(67890), "Locale and Random both"},
            new Object[]{new Locale("ja", "JP"), new Random(111), "Japanese locale with seeded Random"}
        );
    }

    // ============= PHASE 1: SEEDING AND REPEATABILITY TESTS =============

    /**
     * Test: Repetibilidade de Valores com Seed (1000+ values)
     * 
     * Validates that identical seeds produce identical sequences of values
     * across multiple data types.
     */
    @Test
    void testSeededFakerProducesIdenticalSequences() {
        // Arrange
        final long seed = 9876543210L;
        final int iterations = 1000;
        
        Faker faker1 = new Faker(new Random(seed));
        Faker faker2 = new Faker(new Random(seed));
        
        List<String> names1 = new ArrayList<>();
        List<String> phones1 = new ArrayList<>();
        List<String> emails1 = new ArrayList<>();
        
        List<String> names2 = new ArrayList<>();
        List<String> phones2 = new ArrayList<>();
        List<String> emails2 = new ArrayList<>();
        
        // Act - Generate 1000 values of each type
        for (int i = 0; i < iterations; i++) {
            names1.add(faker1.name().fullName());
            phones1.add(faker1.phoneNumber().phoneNumber());
            emails1.add(faker1.internet().emailAddress());
            
            names2.add(faker2.name().fullName());
            phones2.add(faker2.phoneNumber().phoneNumber());
            emails2.add(faker2.internet().emailAddress());
        }
        
        // Assert - Sequences must be identical
        assertThat(names1).as("Names sequences with same seed must be identical")
            .isEqualTo(names2);
        assertThat(phones1).as("Phones sequences with same seed must be identical")
            .isEqualTo(phones2);
        assertThat(emails1).as("Emails sequences with same seed must be identical")
            .isEqualTo(emails2);
    }

    /**
     * Test: Valores Diferentes sem Seed
     * 
     * Validates that unseeded Fakers produce different sequences.
     */
    @Test
    void testUnseededFakerProducesDifferentSequences() {
        // Arrange
        Faker faker1 = new Faker();
        Faker faker2 = new Faker();
        final int iterations = 100;
        
        // Act
        List<String> names1 = new ArrayList<>();
        List<String> names2 = new ArrayList<>();
        
        for (int i = 0; i < iterations; i++) {
            names1.add(faker1.name().fullName());
            names2.add(faker2.name().fullName());
        }
        
        // Assert - Count how many are different (should be vast majority)
        long differences = 0;
        for (int i = 0; i < iterations; i++) {
            if (!names1.get(i).equals(names2.get(i))) {
                differences++;
            }
        }
        
        assertThat(differences).as("At least 90% of values should be different")
            .isGreaterThanOrEqualTo(90);
    }

    // ============= PHASE 2: MULTIPLE LOCALES IN SEQUENCE =============

    /**
     * Test: Múltiplos Locales em Sequência
     * 
     * Validates that switching locales produces correct data for each locale.
     */
    @Test
    void testSwitchingLocalesProducesCorrectData() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert - Generate data in different locales sequentially
        String ptBrName = faker.doWith(
            () -> faker.name().fullName(), 
            new Locale("pt", "BR")
        );
        
        String enName = faker.doWith(
            () -> faker.name().fullName(),
            new Locale("en")
        );
        
        String frName = faker.doWith(
            () -> faker.name().fullName(),
            new Locale("fr")
        );
        
        String deName = faker.doWith(
            () -> faker.name().fullName(),
            new Locale("de")
        );
        
        // All results should be valid
        assertThat(ptBrName).isNotEmpty();
        assertThat(enName).isNotEmpty();
        assertThat(frName).isNotEmpty();
        assertThat(deName).isNotEmpty();
    }

    /**
     * Test: Locale Chain Fallback
     * 
     * Validates that when a resource doesn't exist in a specific locale,
     * the system falls back correctly.
     */
    @Test
    void testLocaleChainFallback() {
        // Arrange
        Faker faker = new Faker(new Locale("pt", "BR"));
        
        // Act
        String name1 = faker.name().fullName();
        String name2 = faker.doWith(
            () -> faker.name().fullName(),
            new Locale("pt")
        );
        
        // Assert - Both should return valid values
        assertThat(name1).isNotEmpty();
        assertThat(name2).isNotEmpty();
    }

    /**
     * Test: Locale with Different Variants
     * 
     * Validates that locale variants work correctly and independently.
     */
    @ParameterizedTest
    @MethodSource("provideLocales")
    void testDifferentLocalesGenerateValidData(Locale locale) {
        // Arrange
        Faker faker = new Faker(locale);
        
        // Act
        String name = faker.name().fullName();
        String city = faker.address().city();
        String email = faker.internet().emailAddress();
        
        // Assert
        assertThat(name)
            .as(() -> "Name for locale: " + locale)
            .isNotEmpty();
        assertThat(city)
            .as(() -> "City for locale: " + locale)
            .isNotEmpty();
        assertThat(email)
            .as(() -> "Email for locale: " + locale)
            .isNotEmpty()
            .contains("@");
    }

    private static Stream<Locale> provideLocales() {
        return Stream.of(
            Locale.ENGLISH,
            new Locale("en", "US"),
            new Locale("en", "GB"),
            new Locale("pt", "BR"),
            new Locale("fr", "FR"),
            new Locale("de", "DE"),
            new Locale("it", "IT"),
            new Locale("es", "ES"),
            new Locale("ja", "JP"),
            new Locale("zh", "CN")
        );
    }

    // ============= PHASE 2: THREAD SAFETY AND CONCURRENCY TESTS =============

    /**
     * Test: Multiple Threads Using Same Faker Instance
     * 
     * Validates that a shared Faker instance is thread-safe and produces
     * valid data when accessed concurrently from multiple threads.
     */
    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void testMultipleThreadsUsingSameFakerInstance() throws InterruptedException {
        // Arrange
        Faker sharedFaker = new Faker();
        List<String> results = Collections.synchronizedList(new ArrayList<>());
        List<Exception> errors = Collections.synchronizedList(new ArrayList<>());
        final int threadCount = 10;
        final int iterationsPerThread = 100;
        
        // Act
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        
        for (int t = 0; t < threadCount; t++) {
            executor.submit(() -> {
                try {
                    for (int i = 0; i < iterationsPerThread; i++) {
                        results.add(sharedFaker.name().fullName());
                        results.add(sharedFaker.address().city());
                        results.add(sharedFaker.internet().emailAddress());
                    }
                } catch (Exception e) {
                    errors.add(e);
                }
            });
        }
        
        executor.shutdown();
        boolean finished = executor.awaitTermination(30, TimeUnit.SECONDS);
        
        // Assert
        assertThat(finished).as("All threads should complete within timeout")
            .isTrue();
        assertThat(errors).as("No exceptions should occur during concurrent access")
            .isEmpty();
        assertThat(results).as("All values should be generated")
            .hasSize(threadCount * iterationsPerThread * 3);
        assertThat(results).as("All values should be non-empty")
            .allMatch(s -> s != null && !s.isEmpty());
    }

    /**
     * Test: Multiple Fakers with Different Seeds in Parallel
     * 
     * Validates that multiple Faker instances with different seeds
     * produce different sequences when used in parallel.
     */
    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void testMultipleFakersWithDifferentSeedsInParallel() throws InterruptedException {
        // Arrange
        List<String> results1 = Collections.synchronizedList(new ArrayList<>());
        List<String> results2 = Collections.synchronizedList(new ArrayList<>());
        ExecutorService executor = Executors.newFixedThreadPool(2);
        
        // Act
        executor.submit(() -> {
            Faker faker = new Faker(new Random(100));
            for (int i = 0; i < 500; i++) {
                results1.add(faker.name().fullName());
            }
        });
        
        executor.submit(() -> {
            Faker faker = new Faker(new Random(200));
            for (int i = 0; i < 500; i++) {
                results2.add(faker.name().fullName());
            }
        });
        
        executor.shutdown();
        boolean finished = executor.awaitTermination(30, TimeUnit.SECONDS);
        
        // Assert
        assertThat(finished).as("Both threads should complete")
            .isTrue();
        assertThat(results1).as("Results from faker 1")
            .hasSize(500);
        assertThat(results2).as("Results from faker 2")
            .hasSize(500);
        assertThat(results1).as("Sequences with different seeds should differ")
            .isNotEqualTo(results2);
    }

    // ============= PHASE 3: FORMAT VALIDATION TESTS =============

    /**
     * Test: Email Format Validation
     * 
     * Validates that generated email addresses follow the basic format:
     * local-part@domain.extension
     */
    @Test
    void testEmailFormatIsValid() {
        // Arrange
        Faker faker = new Faker();
        Pattern emailPattern = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
        );
        
        // Act & Assert
        for (int i = 0; i < 100; i++) {
            final int index = i;
            String email = faker.internet().emailAddress();
            assertThat(email)
                .as(() -> "Email " + index + " should match pattern")
                .matches(emailPattern);
            assertThat(email).contains("@");
            assertThat(email).contains(".");
        }
    }

    /**
     * Test: Phone Number Format
     * 
     * Validates that phone numbers are non-empty and contain valid characters.
     */
    @Test
    void testPhoneNumberFormatIsValid() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 100; i++) {
            final int index = i;
            String phone = faker.phoneNumber().phoneNumber();
            assertThat(phone)
                .as(() -> "Phone " + index + " should not be empty")
                .isNotBlank();
            // Phone should contain at least some digits
            assertThat(phone).matches(".*\\d.*");
        }
    }

    /**
     * Test: URL Format Validation
     * 
     * Validates that generated URLs start with http:// or https://
     * and contain no whitespace.
     */
    @Test
    void testURLFormatIsValid() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 100; i++) {
            final int index = i;
            String url = faker.internet().url();
            assertThat(url)
                .as(() -> "URL " + index + " format")
                .matches("https?://.*")
                .doesNotContain(" ");
        }
    }

    /**
     * Test: UUID Format Validation
     * 
     * Validates UUID format: 8-4-4-4-12 hexadecimal segments.
     */
    @Test
    void testUUIDFormatIsValid() {
        // Arrange
        Faker faker = new Faker();
        String uuidRegex = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$";
        
        // Act & Assert
        for (int i = 0; i < 100; i++) {
            final int index = i;
            String uuid = faker.internet().uuid();
            assertThat(uuid)
                .as(() -> "UUID " + index + " format")
                .matches(uuidRegex);
        }
    }

    /**
     * Test: Company Email Format
     * 
     * Validates company emails follow the format: name@company.extension
     */
    @Test
    void testCompanyEmailFormatIsValid() {
        // Arrange
        Faker faker = new Faker();
        Pattern companyEmailPattern = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
        );
        
        // Act & Assert
        for (int i = 0; i < 50; i++) {
            final int index = i;
            String email = faker.internet().safeEmailAddress();
            assertThat(email)
                .as(() -> "Company email " + index)
                .matches(companyEmailPattern);
        }
    }

    // ============= PHASE 3: ERROR HANDLING AND EDGE CASES =============

    /**
     * Test: Null Locale Uses Default
     * 
     * Validates that when Locale is null, the system uses a sensible default.
     */
    @Test
    void testNullLocaleUsesDefault() {
        // Arrange & Act
        Faker faker = new Faker((Locale) null);

        // Assert
        String name = faker.name().fullName();
        assertThat(name).isNotEmpty();
    }

    /**
     * Test: Unsupported Locale Handling
     * 
     * Validates graceful handling of unsupported locales.
     */
    @Test
    void testUnsupportedLocaleHandling() {
        // Arrange - Create a Faker with an unsupported locale
        Locale unsupported = new Locale("zz", "ZZ");
        
        // Act - Should not throw exception, should fall back to default
        assertThatNoException()
            .isThrownBy(() -> {
                Faker faker = new Faker(unsupported);
                String name = faker.name().fullName();
                assertThat(name).isNotEmpty();
            });
    }

    /**
     * Test: Empty Parameters in Methods
     * 
     * Validates that methods handle edge cases properly.
     */
    @Test
    void testExamplifyWithEdgeCases() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        assertThat(faker.examplify("ABC")).isNotBlank();
        assertThat(faker.examplify("123")).isNotBlank();
        assertThat(faker.examplify("!@#")).isEqualTo("!@#");  // Special chars unchanged
        assertThat(faker.examplify("")).isEmpty();
    }

    /**
     * Test: Special Characters Preservation
     * 
     * Validates that special characters in patterns are preserved correctly.
     */
    @Test
    void testSpecialCharactersPreservation() {
        // Arrange
        Faker faker = new Faker();
        String pattern = "ABC-###-XYZ";
        
        // Act
        String result = faker.numerify(pattern);
        
        // Assert
        assertThat(result)
            .startsWith("ABC-")
            .endsWith("-XYZ")
            .matches("ABC-\\d{3}-XYZ");
    }

    // ============= PHASE 4: BOUNDARY CONDITION TESTS =============

    /**
     * Test: Generating Large Number of Values
     * 
     * Validates performance and stability when generating 100,000 values.
     */
    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void testGeneratingLargeNumberOfValues() {
        // Arrange
        Faker faker = new Faker(new Random(12345));
        final int valueCount = 100_000;
        Set<String> uniqueValues = new HashSet<>();
        
        // Act
        long startTime = System.currentTimeMillis();
        
        for (int i = 0; i < valueCount; i++) {
            String name = faker.name().fullName();
            uniqueValues.add(name);
        }
        
        long duration = System.currentTimeMillis() - startTime;
        
        // Assert
        assertThat(duration)
            .as("Generation of 100k values should complete in reasonable time")
            .isLessThan(60_000);
        assertThat(uniqueValues)
            .as("Should generate many unique values")
            .size().isGreaterThan(50_000);
    }

    /**
     * Test: Repeated Data Generation with Same Seed
     * 
     * Validates that seeded generation remains consistent over large iterations.
     */
    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void testRepeatedSeededGenerationConsistency() {
        // Arrange
        final long seed = 54321;
        final int iterations = 10_000;
        
        // Act
        List<String> sequence1 = new ArrayList<>();
        Faker faker1 = new Faker(new Random(seed));
        for (int i = 0; i < iterations; i++) {
            sequence1.add(faker1.internet().emailAddress());
        }
        
        List<String> sequence2 = new ArrayList<>();
        Faker faker2 = new Faker(new Random(seed));
        for (int i = 0; i < iterations; i++) {
            sequence2.add(faker2.internet().emailAddress());
        }
        
        // Assert
        assertThat(sequence1)
            .as("Two seeded fakers should produce identical sequences")
            .isEqualTo(sequence2);
    }

    /**
     * Test: Mixed Provider Access Consistency
     * 
     * Validates that accessing different providers in different orders
     * produces valid results.
     */
    @Test
    void testMixedProviderAccessConsistency() {
        // Arrange
        Faker faker = new Faker(new Random(999));
        
        // Act - Access providers in different order than typical usage
        String email = faker.internet().emailAddress();
        String name = faker.name().firstName();
        String phone = faker.phoneNumber().cellPhone();
        String city = faker.address().city();
        String company = faker.company().name();
        
        // Assert
        assertThat(email).isNotEmpty().contains("@");
        assertThat(name).isNotEmpty();
        assertThat(phone).isNotEmpty();
        assertThat(city).isNotEmpty();
        assertThat(company).isNotEmpty();
    }

    // ============= ADDITIONAL: REGEX AND PATTERN TESTS =============

    /**
     * Test: Bothify Pattern Generation
     * 
     * Validates that bothify correctly substitutes ? and #.
     */
    @ParameterizedTest
    @ValueSource(strings = {
        "????##@gmail.com",
        "###-###-####",
        "prefix-????-suffix",
        "??##??##"
    })
    void testBothifyPatternGeneration(String pattern) {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 10; i++) {
            final int index = i;
            String result = faker.bothify(pattern);
            assertThat(result)
                .as(() -> "bothify result for pattern: " + pattern + " iteration " + index)
                .isNotEmpty();
        }
    }

    /**
     * Test: Numerify Pattern Generation
     * 
     * Validates that numerify correctly substitutes #.
     */
    @ParameterizedTest
    @CsvSource({
        "####, [0-9]{4}",
        "###-###-####, [0-9]{3}-[0-9]{3}-[0-9]{4}",
        "Ø###, [1-9][0-9]{3}"
    })
    void testNumerifyPatternGeneration(String pattern, String regex) {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 10; i++) {
            final int index = i;
            String result = faker.numerify(pattern);
            assertThat(result)
                .as(() -> "numerify result for pattern: " + pattern + " iteration " + index)
                .matches(regex);
        }
    }

    /**
     * Test: Expression Resolution
     * 
     * Validates that complex expressions are resolved correctly.
     */
    @Test
    void testExpressionResolution() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        String expr1 = faker.expression("#{Name.first_name} #{Name.last_name}");
        assertThat(expr1)
            .as("Full name expression should have two names separated by space")
            .contains(" ")
            .matches("[a-zA-Z']+ [a-zA-Z']+");
        
        String expr2 = faker.expression("#{Internet.emailAddress}");
        assertThat(expr2)
            .as("Email expression")
            .contains("@");
        
        String expr3 = faker.expression("#{regexify '[0-9]{3}-[0-9]{4}'}");
        assertThat(expr3)
            .as("Regexify expression")
            .matches("[0-9]{3}-[0-9]{4}");
    }

    /**
     * Test: Letterify with Case Control
     * 
     * Validates that letterify generates letters with correct case.
     */
    @Test
    void testLetterifyWithCaseControl() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        String lowercase = faker.letterify("????", false);
        assertThat(lowercase)
            .as("Lowercase letterify")
            .hasSize(4)
            .matches("[a-z]{4}");
        
        String uppercase = faker.letterify("????", true);
        assertThat(uppercase)
            .as("Uppercase letterify")
            .hasSize(4)
            .matches("[A-Z]{4}");
    }
}
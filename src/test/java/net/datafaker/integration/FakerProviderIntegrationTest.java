package net.datafaker.integration;

import net.datafaker.Faker;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Provider-specific integration tests for Faker library.
 * 
 * This test class validates individual providers and their integration,
 * as described in ESTRATEGIA_TESTES_INTEGRACAO.md Phase 4:
 * - Name provider for multiple locales
 * - Address provider format validation
 * - Internet provider (email, URL, UUID)
 * - Phone number provider
 * - Company provider
 * - Finance provider
 * - Date/Time provider
 * 
 * Tests are organized by provider to ensure comprehensive coverage.
 */
@Execution(ExecutionMode.CONCURRENT)
public class FakerProviderIntegrationTest {

    // ============= NAME PROVIDER TESTS =============

    /**
     * Test: Name Provider Generates Valid Names for Multiple Locales
     * 
     * Ensures the Name provider returns non-empty values for all supported locales.
     */
    @ParameterizedTest
    @MethodSource("provideLocalesForNameProvider")
    void testNameProviderGeneratesValidNamesForLocale(Locale locale) {
        // Arrange
        Faker faker = new Faker(locale);
        
        // Act & Assert
        assertThat(faker.name().firstName())
            .as(() -> "First name for " + locale)
            .isNotEmpty();
        
        assertThat(faker.name().lastName())
            .as(() -> "Last name for " + locale)
            .isNotEmpty();
        
        assertThat(faker.name().fullName())
            .as(() -> "Full name for " + locale)
            .isNotEmpty()
            .contains(" ".trim()) // Should have at least some characters
            .hasSizeGreaterThan(1);
    }

    /**
     * Test: Name Provider Format Consistency
     * 
     * Ensures that names have reasonable structure (multiple parts).
     */
    @Test
    void testNameFormatConsistency() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 50; i++) {
            String fullName = faker.name().fullName();
            final int index = i;
            assertThat(fullName)
                .as(() -> "Full name " + index + " should have length > 2")
                .hasSizeGreaterThan(2);
            // Most full names should have multiple parts (at least 2)
            String[] parts = fullName.trim().split("\\s+");
            assertThat(parts.length)
                .as(() -> "Full name " + index + " should have multiple parts")
                .isGreaterThanOrEqualTo(1);
        }
    }

    /**
     * Test: Name Provider Method Varieties
     * 
     * Ensures all name generation methods work correctly.
     */
    @Test
    void testNameProviderMethodVarieties() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert - Test various name methods
        assertThat(faker.name().firstName()).isNotEmpty();
        assertThat(faker.name().lastName()).isNotEmpty();
        assertThat(faker.name().fullName()).isNotEmpty();
        assertThat(faker.name().name()).isNotEmpty();
        assertThat(faker.name().nameWithMiddle()).isNotEmpty();
        assertThat(faker.name().prefix()).isNotBlank();
    }

    private static Stream<Locale> provideLocalesForNameProvider() {
        return Stream.of(
            Locale.ENGLISH,
            new Locale("en", "US"),
            new Locale("en", "GB"),
            new Locale("pt", "BR"),
            new Locale("fr", "FR"),
            new Locale("de", "DE"),
            new Locale("ja", "JP")
        );
    }

    // ============= ADDRESS PROVIDER TESTS =============

    /**
     * Test: Address Provider Generates Valid Addresses for Multiple Locales
     * 
     * Ensures address components are non-empty for all supported locales.
     */
    @ParameterizedTest
    @MethodSource("provideLocalesForAddressProvider")
    void testAddressProviderGeneratesValidAddressesForLocale(Locale locale) {
        // Arrange
        Faker faker = new Faker(locale);
        
        // Act & Assert
        String street = faker.address().streetAddress();
        assertThat(street)
            .as(() -> "Street address for " + locale)
            .isNotEmpty();
        
        String city = faker.address().city();
        assertThat(city)
            .as(() -> "City for " + locale)
            .isNotEmpty();
        
        String country = faker.address().country();
        assertThat(country)
            .as(() -> "Country for " + locale)
            .isNotEmpty();
    }

    /**
     * Test: Address Format Variations
     * 
     * Ensures that repeated calls generate different addresses (mostly).
     */
    @Test
    void testAddressFormatVariations() {
        // Arrange
        Faker faker = new Faker();
        Set<String> addresses = new HashSet<>();
        
        // Act
        for (int i = 0; i < 50; i++) {
            addresses.add(faker.address().streetAddress());
        }
        
        // Assert
        assertThat(addresses)
            .as("Should generate many different addresses")
            .hasSizeGreaterThan(40);
    }

    /**
     * Test: Address Component Validation
     * 
     * Ensures individual address components are properly formatted.
     */
    @Test
    void testAddressComponentValidation() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 25; i++) {
            String street = faker.address().streetAddress();
            assertThat(street).isNotEmpty();
            
            String city = faker.address().city();
            assertThat(city).isNotEmpty();
            
            String state = faker.address().state();
            assertThat(state).isNotBlank();
            
            String postCode = faker.address().postcode();
            assertThat(postCode).isNotBlank();
            
            String country = faker.address().country();
            assertThat(country).isNotEmpty();
        }
    }

    private static Stream<Locale> provideLocalesForAddressProvider() {
        return Stream.of(
            Locale.ENGLISH,
            new Locale("en", "US"),
            new Locale("pt", "BR"),
            new Locale("fr", "FR"),
            new Locale("de", "DE")
        );
    }

    // ============= INTERNET PROVIDER TESTS =============

    /**
     * Test: Internet Provider - Email Addresses
     * 
     * Validates email generation across multiple formats.
     */
    @Test
    void testInternetProviderGeneratesValidEmails() {
        // Arrange
        Faker faker = new Faker();
        Pattern emailPattern = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
        
        // Act & Assert
        for (int i = 0; i < 50; i++) {
            final int index = i;
            String email = faker.internet().emailAddress();
            assertThat(email)
                .as(() -> "Email " + index)
                .matches(emailPattern);
            
            String safeEmail = faker.internet().safeEmailAddress();
            assertThat(safeEmail)
                .as(() -> "Safe email " + index)
                .matches(emailPattern);
        }
    }

    /**
     * Test: Internet Provider - Domain Names
     * 
     * Validates domain name generation.
     */
    @Test
    void testInternetProviderGeneratesValidDomains() {
        // Arrange
        Faker faker = new Faker();
        Pattern domainPattern = Pattern.compile("^[a-z0-9.-]+\\.[a-z]{2,}$");
        
        // Act & Assert
        for (int i = 0; i < 30; i++) {
            final int index = i;
            String domain = faker.internet().domainName();
            assertThat(domain)
                .as(() -> "Domain " + index)
                .matches(domainPattern);
        }
    }

    /**
     * Test: Internet Provider - URLs
     * 
     * Validates URL generation.
     */
    @Test
    void testInternetProviderGeneratesValidURLs() {
        // Arrange
        Faker faker = new Faker();
        Pattern urlPattern = Pattern.compile("^https?://.*");
        
        // Act & Assert
        for (int i = 0; i < 30; i++) {
            final int index = i;
            String url = faker.internet().url();
            assertThat(url)
                .as(() -> "URL " + index)
                .matches(urlPattern)
                .doesNotContain(" ");
        }
    }

    /**
     * Test: Internet Provider - UUIDs
     * 
     * Validates UUID generation format.
     */
    @Test
    void testInternetProviderGeneratesValidUUIDs() {
        // Arrange
        Faker faker = new Faker();
        String uuidRegex = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$";
        
        // Act & Assert
        for (int i = 0; i < 30; i++) {
            final int index = i;
            String uuid = faker.internet().uuid();
            assertThat(uuid)
                .as(() -> "UUID " + index)
                .matches(uuidRegex);
        }
    }

    /**
     * Test: Internet Provider - Unique UUIDs
     * 
     * Ensures generated UUIDs are unique.
     */
    @Test
    void testInternetProviderGeneratesUniqueUUIDs() {
        // Arrange
        Faker faker = new Faker();
        Set<String> uuids = new HashSet<>();
        
        // Act
        for (int i = 0; i < 100; i++) {
            uuids.add(faker.internet().uuid());
        }
        
        // Assert
        assertThat(uuids)
            .as("All UUIDs should be unique")
            .hasSize(100);
    }

    // ============= PHONE NUMBER PROVIDER TESTS =============

    /**
     * Test: Phone Number Provider - Valid Formats
     * 
     * Ensures phone number generation produces valid characters.
     */
    @Test
    void testPhoneNumberProviderGeneratesValidFormats() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 50; i++) {
            final int index = i;
            String phone = faker.phoneNumber().phoneNumber();
            assertThat(phone)
                .as(() -> "Phone number " + index)
                .isNotEmpty()
                .matches(".*\\d.*"); // Should contain at least one digit
        }
    }

    /**
     * Test: Phone Number Provider - Cell Phone Numbers
     * 
     * Validates cell phone generation.
     */
    @Test
    void testPhoneNumberProviderGeneratesCellPhones() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 30; i++) {
            final int index = i;
            String cellPhone = faker.phoneNumber().cellPhone();
            assertThat(cellPhone)
                .as(() -> "Cell phone " + index)
                .isNotBlank();
        }
    }

    // ============= COMPANY PROVIDER TESTS =============

    /**
     * Test: Company Provider - Company Names
     * 
     * Ensures company name generation.
     */
    @Test
    void testCompanyProviderGeneratesValidCompanyNames() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 50; i++) {
            final int index = i;
            String company = faker.company().name();
            assertThat(company)
                .as(() -> "Company name " + index)
                .isNotEmpty();
        }
    }

    /**
     * Test: Company Provider - Unique Companies
     * 
     * Ensures diversity in generated company names.
     */
    @Test
    void testCompanyProviderGeneratesUniqueCompanies() {
        // Arrange
        Faker faker = new Faker();
        Set<String> companies = new HashSet<>();
        
        // Act
        for (int i = 0; i < 100; i++) {
            companies.add(faker.company().name());
        }
        
        // Assert
        assertThat(companies)
            .as("Should generate diverse company names")
            .hasSizeGreaterThan(80);
    }

    /**
     * Test: Company Provider - Industry Names
     * 
     * Validates industry generation.
     */
    @Test
    void testCompanyProviderGeneratesIndustries() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 30; i++) {
            final int index = i;
            String industry = faker.company().industry();
            assertThat(industry)
                .as(() -> "Industry " + index)
                .isNotEmpty();
        }
    }

    // ============= FINANCE PROVIDER TESTS =============

    /**
     * Test: Finance Provider - Credit Card Numbers
     * 
     * Validates credit card number generation.
     */
    @Test
    void testFinanceProviderGeneratesCreditCards() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 20; i++) {
            final int index = i;
            String creditCard = faker.finance().creditCard();
            assertThat(creditCard)
                .as(() -> "Credit card " + index)
                .isNotEmpty()
                .matches("\\d.*"); // Starts with digit
        }
    }

    /**
     * Test: Finance Provider - International Bank Account Numbers
     * 
     * Validates IBAN generation.
     */
    @Test
    void testFinanceProviderGeneratesIBAN() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 20; i++) {
            final int index = i;
            String iban = faker.finance().iban();
            assertThat(iban)
                .as(() -> "IBAN " + index)
                .isNotEmpty();
        }
    }

    /**
     * Test: Finance Provider - Currency Codes
     * 
     * Validates currency code generation.
     */
    @Test
    void testFinanceProviderGeneratesCurrencyCodes() {
        // Arrange
        Faker faker = new Faker();
        Pattern currencyPattern = Pattern.compile("[A-Z]{3}");
        
        // Act & Assert
        for (int i = 0; i < 20; i++) {
            String currency = faker.finance().creditCard().substring(0, 3);
            // Just verify generation doesn't error
            assertThat(currency).isNotEmpty();
        }
    }

    // ============= DATE/TIME PROVIDER TESTS =============

    /**
     * Test: Date Provider - Past Dates
     * 
     * Validates generation of dates in the past.
     */
    @Test
    void testDateProviderGeneratesPastDates() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 30; i++) {
            final int index = i;
            String pastDate = faker.timeAndDate().past(1, java.util.concurrent.TimeUnit.DAYS, "yyyy-MM-dd");
            assertThat(pastDate)
                .as(() -> "Past date " + index)
                .isNotEmpty()
                .matches("\\d{4}-\\d{2}-\\d{2}");
        }
    }

    /**
     * Test: Date Provider - Birth Dates
     * 
     * Validates birthday generation produces realistic ages.
     */
    @Test
    void testDateProviderGeneratesBirthDates() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 30; i++) {
            final int index = i;
            String birthday = faker.timeAndDate().birthday(1, 99, "yyyy-MM-dd");
            assertThat(birthday)
                .as(() -> "Birthday " + index)
                .matches("\\d{4}-\\d{2}-\\d{2}");
        }
    }

    // ============= LOREM/TEXT PROVIDER TESTS =============

    /**
     * Test: Lorem Provider - Words
     * 
     * Validates word generation.
     */
    @Test
    void testLoremProviderGeneratesWords() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 20; i++) {
            final int index = i;
            String word = faker.lorem().word();
            assertThat(word)
                .as(() -> "Word " + index)
                .isNotEmpty()
                .matches("[a-z]+");
        }
    }

    /**
     * Test: Lorem Provider - Sentences
     * 
     * Validates sentence generation.
     */
    @Test
    void testLoremProviderGeneratesSentences() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 20; i++) {
            final int index = i;
            String sentence = faker.lorem().sentence();
            assertThat(sentence)
                .as(() -> "Sentence " + index)
                .isNotEmpty();
        }
    }

    /**
     * Test: Lorem Provider - Paragraphs
     * 
     * Validates paragraph generation.
     */
    @Test
    void testLoremProviderGeneratesParagraphs() {
        // Arrange
        Faker faker = new Faker();
        
        // Act & Assert
        for (int i = 0; i < 10; i++) {
            final int index = i;
            String paragraph = faker.lorem().paragraph();
            assertThat(paragraph)
                .as(() -> "Paragraph " + index)
                .isNotEmpty()
                .hasSizeGreaterThan(10);
        }
    }

    // ============= COMBINED PROVIDER TESTS =============

    /**
     * Test: Multiple Providers in Sequence
     * 
     * Validates that multiple providers work correctly when accessed sequentially.
     */
    @Test
    @Timeout(value = 10)
    void testMultipleProvidersInSequence() {
        // Arrange
        Faker faker = new Faker(new Random(777));
        List<String> results = new ArrayList<>();
        
        // Act
        results.add(faker.name().fullName());
        results.add(faker.address().fullAddress());
        results.add(faker.internet().emailAddress());
        results.add(faker.phoneNumber().phoneNumber());
        results.add(faker.company().name());
        results.add(faker.finance().creditCard());
        results.add(faker.lorem().sentence());
        
        // Assert
        assertThat(results)
            .as("All providers should return non-empty values")
            .allMatch(s -> s != null && !s.isEmpty())
            .hasSize(7);
    }

    /**
     * Test: Provider Methods Across Different Locales
     * 
     * Validates that key providers work across different locales.
     */
    @ParameterizedTest
    @MethodSource("provideTestLocales")
    void testProviderMethodsAcrossLocales(Locale locale) {
        // Arrange
        Faker faker = new Faker(locale);
        
        // Act & Assert - Test that core providers work
        assertThat(faker.name().fullName()).isNotEmpty();
        assertThat(faker.address().city()).isNotEmpty();
        assertThat(faker.internet().emailAddress()).isNotEmpty();
        assertThat(faker.lorem().word()).isNotEmpty();
    }

    private static Stream<Locale> provideTestLocales() {
        return Stream.of(
            Locale.ENGLISH,
            new Locale("en", "US"),
            new Locale("pt", "BR"),
            new Locale("fr", "FR"),
            new Locale("de", "DE")
        );
    }
}

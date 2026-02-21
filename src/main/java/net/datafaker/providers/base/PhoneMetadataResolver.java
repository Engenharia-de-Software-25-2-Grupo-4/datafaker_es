package net.datafaker.providers.base;

import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonemetadata;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import static java.util.Objects.requireNonNull;

interface PhoneMetadataResolver {
    Phonemetadata.PhoneMetadata resolve(String countryCodeIso2);

    static PhoneMetadataResolver reflective(PhoneNumberUtil phoneNumberUtil) {
        return new ReflectivePhoneMetadataResolver(phoneNumberUtil);
    }

    final class ReflectivePhoneMetadataResolver implements PhoneMetadataResolver {
        private final PhoneNumberUtil phoneNumberUtil;

        private ReflectivePhoneMetadataResolver(PhoneNumberUtil phoneNumberUtil) {
            this.phoneNumberUtil = phoneNumberUtil;
        }

        @Override
        public Phonemetadata.PhoneMetadata resolve(String countryCodeIso2) {
            try {
                Method method = phoneNumberUtil.getClass().getDeclaredMethod("getMetadataForRegion", String.class);
                method.setAccessible(true);
                Phonemetadata.PhoneMetadata metadata =
                    (Phonemetadata.PhoneMetadata) method.invoke(phoneNumberUtil, countryCodeIso2);
                return requireNonNull(metadata, () -> "Unsupported country code: %s".formatted(countryCodeIso2));
            } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
                throw new RuntimeException("Failed to extract phone number metadata for region " + countryCodeIso2, e);
            }
        }
    }
}

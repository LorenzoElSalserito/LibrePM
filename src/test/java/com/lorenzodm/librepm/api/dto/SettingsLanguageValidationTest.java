package com.lorenzodm.librepm.api.dto;

import com.lorenzodm.librepm.api.dto.request.UpdateUserSettingsRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every language the interface offers can be saved in the settings; nothing else can. */
class SettingsLanguageValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void open() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    private static UpdateUserSettingsRequest withLanguage(String language) {
        return new UpdateUserSettingsRequest(null, language, null, null, null, null);
    }

    @Test
    void theEightInterfaceLanguagesAreAccepted() {
        for (String language : List.of("it", "en", "de", "es", "fr", "nl", "pl", "pt")) {
            assertTrue(validator.validate(withLanguage(language)).isEmpty(), language);
        }
    }

    @Test
    void otherCodesAndRegionalTagsAreRefused() {
        for (String language : List.of("xx", "pt-PT", "FR", "", "it ")) {
            assertEquals(1, validator.validate(withLanguage(language)).size(), language);
        }
    }
}

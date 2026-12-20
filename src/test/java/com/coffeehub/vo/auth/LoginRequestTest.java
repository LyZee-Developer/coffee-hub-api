package com.coffeehub.vo.auth;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Login rules of the Feature 4 contract: username 3-50 of letters, digits, dot, underscore, dash. */
class LoginRequestTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeFactory() {
        factory.close();
    }

    private static List<String> messagesFor(String username, String password, String field) {
        return validator.validate(new LoginRequest(username, password)).stream()
                .filter(violation -> violation.getPropertyPath().toString().equals(field))
                .map(violation -> violation.getMessage())
                .toList();
    }

    @ParameterizedTest
    @ValueSource(strings = {"own", "owner", "Sokha.Chan", "a_b-c.9", "123"})
    void acceptsAValidUsername(String username) {
        assertThat(validator.validate(new LoginRequest(username, "pw"))).isEmpty();
    }

    @Test
    void aMaximumLengthUsernameIsAccepted() {
        assertThat(validator.validate(new LoginRequest("a".repeat(50), "pw"))).isEmpty();
    }

    @Test
    void surroundingSpacesAreTrimmedBeforeValidation() {
        LoginRequest request = new LoginRequest("  owner  ", " pw ");

        assertThat(request.username()).isEqualTo("owner");
        assertThat(request.password()).isEqualTo(" pw "); // passwords are never trimmed
        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void aBlankUsernameGetsOnlyTheRequiredMessage(String username) {
        assertThat(messagesFor(username, "pw", "username")).containsExactly("Enter your username.");
    }

    @Test
    void aMissingUsernameGetsTheRequiredMessage() {
        assertThat(messagesFor(null, "pw", "username")).containsExactly("Enter your username.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ab", "has space", "sokha@example.test", "ឈ្មោះ", "semi;colon"})
    void aBadUsernameGetsTheFormatMessage(String username) {
        assertThat(messagesFor(username, "pw", "username"))
                .containsExactly("Username is 3–50 letters, digits, dot, dash or underscore.");
    }

    @Test
    void aTooLongUsernameGetsTheFormatMessage() {
        assertThat(messagesFor("a".repeat(51), "pw", "username"))
                .containsExactly("Username is 3–50 letters, digits, dot, dash or underscore.");
    }

    @Test
    void aBlankPasswordGetsTheRequiredMessage() {
        assertThat(messagesFor("owner", "", "password")).containsExactly("Enter your password.");
    }

    @Test
    void aPasswordOver128CharactersIsRejectedAndOneOf128IsAccepted() {
        assertThat(messagesFor("owner", "p".repeat(129), "password")).containsExactly("Password is too long.");
        assertThat(messagesFor("owner", "p".repeat(128), "password")).isEmpty();
    }

    @Test
    void toStringNeverShowsTheCredentials() {
        assertThat(new LoginRequest("owner", "secret-pw").toString()).doesNotContain("secret-pw", "owner");
    }
}

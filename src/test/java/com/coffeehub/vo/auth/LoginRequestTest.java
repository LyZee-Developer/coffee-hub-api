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

/** Login body rules: username and password are required; no username format rule and no trimming (owner's edit 2026-12-21). */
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
        return validator.validate(request(username, password)).stream()
                .filter(violation -> violation.getPropertyPath().toString().equals(field))
                .map(violation -> violation.getMessage())
                .toList();
    }

    @ParameterizedTest
    @ValueSource(strings = {"own", "owner", "Sokha.Chan", "a_b-c.9", "123", "admin@9900"})
    void acceptsAValidUsername(String username) {
        assertThat(validator.validate(request(username, "pw"))).isEmpty();
    }

    @Test
    void usernameAndPasswordAreKeptExactlyAsSent() {
        LoginRequest request = request("  owner  ", " pw ");

        assertThat(request.getUsername()).isEqualTo("  owner  ");
        assertThat(request.getPassword()).isEqualTo(" pw ");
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
        assertThat(request("owner", "secret-pw").toString()).doesNotContain("secret-pw", "owner");
    }

    /** Builds the request the way Jackson does: no-args constructor, then the setters. */
    private static LoginRequest request(String username, String password) {
        LoginRequest request = new LoginRequest();
        request.setUsername(username);
        request.setPassword(password);
        return request;
    }
}

package com.coffeehub.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.util.Base64;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.oauth2.jwt.JwtDecoder;

class JwtConfigTest {

    private static final String GOOD = Base64.getEncoder().encodeToString(new byte[32]);
    private static final String SHORT = Base64.getEncoder().encodeToString(new byte[31]);

    @Test
    void acceptsABase64SecretOfAtLeast32Bytes() {
        SecretKey key = JwtConfig.parseSecret(GOOD);
        assertThat(key.getEncoded()).hasSize(32);
        assertThat(key.getAlgorithm()).isEqualTo("HmacSHA256");
    }

    @Test
    void rejectsMissingBlankShortAndNonBase64SecretsWithoutEchoingThem() {
        assertThatThrownBy(() -> JwtConfig.parseSecret(null)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> JwtConfig.parseSecret("  ")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> JwtConfig.parseSecret(SHORT))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining(SHORT);
        assertThatThrownBy(() -> JwtConfig.parseSecret("not base64 !!!"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("not base64");
    }

    @Test
    void applicationContextFailsToStartWithoutAValidSecret() {
        ApplicationContextRunner runner = new ApplicationContextRunner()
                .withUserConfiguration(JwtConfig.class)
                .withBean(Clock.class, Clock::systemUTC);

        runner.withPropertyValues("coffeehub.auth.jwt-secret=").run(ctx -> assertThat(ctx).hasFailed());
        runner.withPropertyValues("coffeehub.auth.jwt-secret=" + SHORT).run(ctx -> assertThat(ctx).hasFailed());
        runner.withPropertyValues("coffeehub.auth.jwt-secret=" + GOOD)
                .run(ctx -> assertThat(ctx).hasNotFailed().hasSingleBean(JwtDecoder.class));
    }
}

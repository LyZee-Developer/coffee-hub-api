package com.coffeehub.config;

import com.coffeehub.constant.ApiUrlConstant;
import com.coffeehub.constant.AuthConstant;
import com.coffeehub.security.AuthCookieService;
import com.coffeehub.security.CookieBearerTokenResolver;
import com.coffeehub.security.CsrfCookieFilter;
import com.coffeehub.security.PasswordChangeGateFilter;
import com.coffeehub.security.RestAccessDeniedHandler;
import com.coffeehub.security.RestAuthenticationEntryPoint;
import com.coffeehub.security.SessionAuthenticationConverter;
import com.coffeehub.security.SpaCsrfTokenRepository;
import com.coffeehub.service.SessionUserService;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Cookie-based JWT session (stateless), CSRF protection with a readable XSRF-TOKEN cookie, and RFC 7807 errors
 * for 401/403. Public endpoints: see {@link ApiUrlConstant}; everything else needs a valid session.
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(AuthProperties.class)
@Import({ClockConfig.class, JwtConfig.class})
public class SecurityConfig {

    @Bean
    public CsrfTokenRepository csrfTokenRepository(AuthProperties properties) {
        return new SpaCsrfTokenRepository(properties.secureCookie());
    }

    @Bean
    public AuthCookieService authCookieService(AuthProperties properties, CsrfTokenRepository csrfTokenRepository,
            Clock clock) {
        return new AuthCookieService(properties, csrfTokenRepository, clock);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtDecoder jwtDecoder,
            SessionUserService sessionUserService, CsrfTokenRepository csrfTokenRepository,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) throws Exception {

        RequestMatcher csrfExempt = matchers(HttpMethod.POST, ApiUrlConstant.CSRF_EXEMPT_POST_URLS);
        List<RequestMatcher> publicRequests = new ArrayList<>();
        publicRequests.add(matchers(HttpMethod.GET, ApiUrlConstant.PUBLIC_GET_URLS));
        publicRequests.add(matchers(HttpMethod.POST, ApiUrlConstant.PUBLIC_POST_URLS));
        RequestMatcher ignoreCookie = new OrRequestMatcher(publicRequests);

        // Still allowed while a password change is pending (Feature 2 contract 1.2).
        List<RequestMatcher> allowedWhilePending = new ArrayList<>();
        allowedWhilePending.add(matchers(HttpMethod.GET, ApiUrlConstant.AUTH_ME));
        allowedWhilePending.add(matchers(HttpMethod.POST, ApiUrlConstant.AUTH_LOGOUT));
        allowedWhilePending.add(matchers(HttpMethod.PUT, ApiUrlConstant.AUTH_PASSWORD));
        PasswordChangeGateFilter passwordChangeGate = new PasswordChangeGateFilter(exceptionResolver,
                new OrRequestMatcher(allowedWhilePending));

        RestAuthenticationEntryPoint entryPoint = new RestAuthenticationEntryPoint(exceptionResolver);
        RestAccessDeniedHandler accessDeniedHandler = new RestAccessDeniedHandler(exceptionResolver);

        // Built by hand instead of http.oauth2ResourceServer(): that DSL registers a CSRF override for every request
        // that carries a bearer token, which here would switch CSRF protection off for every cookie session.
        JwtAuthenticationProvider provider = new JwtAuthenticationProvider(jwtDecoder);
        provider.setJwtAuthenticationConverter(new SessionAuthenticationConverter(sessionUserService));
        BearerTokenAuthenticationFilter bearerTokenFilter = new BearerTokenAuthenticationFilter(new ProviderManager(provider));
        bearerTokenFilter.setBearerTokenResolver(new CookieBearerTokenResolver(ignoreCookie));
        bearerTokenFilter.setAuthenticationFailureHandler(entryPoint::commence);

        return http
                // Plain (non-XOR) handler so the header carries the same value as the readable cookie.
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        // No token rotation when a request authenticates: that is done once, at login, by the controller.
                        .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy())
                        .ignoringRequestMatchers(csrfExempt))
                .addFilterAfter(new CsrfCookieFilter(csrfExempt), CsrfFilter.class)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, ApiUrlConstant.PUBLIC_GET_URLS).permitAll()
                        .requestMatchers(HttpMethod.POST, ApiUrlConstant.PUBLIC_POST_URLS).permitAll()
                        // Owner-only here as well as @PreAuthorize on the controller: the controller annotation
                        // runs after request-body validation, this one runs before it (contract 3.10.1: 403 before 400).
                        .requestMatchers(ApiUrlConstant.EMPLOYEES, ApiUrlConstant.EMPLOYEES + "/**")
                                .hasRole("OWNER")
                        // Branch management (Feature 3, contract 2): owner only, same reason as above.
                        .requestMatchers(ApiUrlConstant.BRANCHES, ApiUrlConstant.BRANCHES + "/**")
                                .hasRole("OWNER")
                        .anyRequest().authenticated())
                .addFilter(bearerTokenFilter)
                .addFilterAfter(passwordChangeGate, BearerTokenAuthenticationFilter.class)
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .build();
    }

    private static RequestMatcher matchers(HttpMethod method, String... patterns) {
        List<RequestMatcher> list = new ArrayList<>();
        for (String pattern : patterns) {
            list.add(PathPatternRequestMatcher.withDefaults().matcher(method, pattern));
        }
        return new OrRequestMatcher(list);
    }
}

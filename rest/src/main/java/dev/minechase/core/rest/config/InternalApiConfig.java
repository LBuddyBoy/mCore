package dev.minechase.core.rest.config;

import dev.minechase.core.rest.security.InternalApiKeyFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

import java.util.Arrays;
import java.util.List;

/**
 * Security for /api/internal/**, the routes game servers call instead of using Mongo.
 * <p>
 * These routes don't use the website's JWT login. Each request needs an X-Api-Key header that
 * matches one of app.internal.api-keys. This chain runs before the website chain in {@link SecurityConfig}.
 * Keep these routes on the private network: they can change ranks.
 */
@Configuration
public class InternalApiConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain internalApiFilterChain(
            HttpSecurity http,
            @Value("${app.internal.api-keys:}") String apiKeys
    ) throws Exception {
        List<String> keys = Arrays.stream(apiKeys.split(","))
                .map(String::trim)
                .filter(key -> !key.isEmpty())
                .toList();

        http
                .securityMatcher("/api/internal/**")
                .csrf(AbstractHttpConfigurer::disable)
                .cors(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new InternalApiKeyFilter(keys), AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated());

        return http.build();
    }

}

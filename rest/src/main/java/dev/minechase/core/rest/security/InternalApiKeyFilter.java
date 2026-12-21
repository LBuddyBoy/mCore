package dev.minechase.core.rest.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

/**
 * Lets a request through to /api/internal/** only if its X-Api-Key header is one of the configured keys.
 * The caller's X-Server-Name becomes the authenticated name, for logs.
 */
public class InternalApiKeyFilter extends OncePerRequestFilter {

    public static final String API_KEY_HEADER = "X-Api-Key";
    public static final String SERVER_NAME_HEADER = "X-Server-Name";

    private final List<byte[]> keys;

    public InternalApiKeyFilter(List<String> keys) {
        this.keys = keys.stream().map(key -> key.getBytes(StandardCharsets.UTF_8)).toList();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String provided = request.getHeader(API_KEY_HEADER);

        if (this.keys.isEmpty()) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "No internal API keys are configured (app.internal.api-keys).");
            return;
        }

        if (provided == null || !this.matches(provided.getBytes(StandardCharsets.UTF_8))) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Missing or wrong X-Api-Key.");
            return;
        }

        String serverName = request.getHeader(SERVER_NAME_HEADER);
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                serverName == null ? "unknown-server" : serverName,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_GAME_SERVER"))
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        try {
            chain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private boolean matches(byte[] provided) {
        boolean matched = false;

        // Compare against every key in constant time so timing doesn't reveal which key is close.
        for (byte[] key : this.keys) {
            matched |= MessageDigest.isEqual(key, provided);
        }

        return matched;
    }

}

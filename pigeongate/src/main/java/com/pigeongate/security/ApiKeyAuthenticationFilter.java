package com.pigeongate.security;

import com.pigeongate.domain.ApiKey;
import com.pigeongate.domain.ApiKeyRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Authenticates evaluation requests via the {@code X-API-Key} header. We never
 * compare raw keys: the header is hashed and looked up. A successful lookup
 * places an {@link ApiKeyAuthentication} in the security context so downstream
 * controllers know which environment is being evaluated.
 */
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-API-Key";
    private static final String AUTHORITY = "ROLE_API_KEY";

    private final ApiKeyRepository repository;
    private final ApiKeyHasher hasher;

    public ApiKeyAuthenticationFilter(ApiKeyRepository repository, ApiKeyHasher hasher) {
        this.repository = repository;
        this.hasher = hasher;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String headerValue = request.getHeader(HEADER);
        if (headerValue != null && !headerValue.isBlank()) {
            Optional<ApiKey> match = repository.findByKeyHash(hasher.hash(headerValue.trim()));
            if (match.isPresent() && match.get().isActive()) {
                ApiKey key = match.get();
                key.setLastUsedAt(OffsetDateTime.now());
                repository.save(key);

                ApiKeyAuthentication auth = new ApiKeyAuthentication(
                        key.getId(),
                        key.getEnvironment().getId(),
                        List.of(new SimpleGrantedAuthority(AUTHORITY)));
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        chain.doFilter(request, response);
    }

    public static final class ApiKeyAuthentication extends UsernamePasswordAuthenticationToken {

        private final Long apiKeyId;
        private final Long environmentId;

        public ApiKeyAuthentication(Long apiKeyId, Long environmentId,
                                    List<SimpleGrantedAuthority> authorities) {
            super("api-key:" + apiKeyId, "n/a", authorities);
            this.apiKeyId = apiKeyId;
            this.environmentId = environmentId;
            setAuthenticated(true);
        }

        public Long getApiKeyId() {
            return apiKeyId;
        }

        public Long getEnvironmentId() {
            return environmentId;
        }
    }
}

package tesoreria.compras.configuration.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.util.List;

/**
 * Configura la validación del JWT emitido por tesorería-core y registra el filtro que
 * expone su {@code sub} como {@code X-User-Id} antes de los controllers y el PEP.
 */
@Configuration
public class JwtIdentityConfiguration {

    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${app.security.jwk-set-uri:http://tesoreria-core-service:8092/api/tesoreria/core/auth/jwks}")
            String jwkSetUri,
            @Value("${app.security.issuer:tesoreria-core}") String issuer,
            @Value("${app.security.audiences:tesoreria,tesoreria-compras-service}") String audiences) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                new AudienceValidator(audiences));
        decoder.setJwtValidator(validator);
        return decoder;
    }

    public static class AudienceValidator implements OAuth2TokenValidator<Jwt> {
        private final List<String> allowed;

        public AudienceValidator(String audiences) {
            this.allowed = List.of(audiences.split(",")).stream()
                    .map(String::trim)
                    .filter(a -> !a.isEmpty())
                    .toList();
        }

        @Override
        public OAuth2TokenValidatorResult validate(Jwt token) {
            List<String> tokenAudiences = token.getAudience();
            if (tokenAudiences != null && tokenAudiences.stream().anyMatch(allowed::contains)) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "La audiencia del token no es válida", null));
        }
    }

    @Bean
    public FilterRegistrationBean<JwtIdentityRequestFilter> jwtIdentityRequestFilter(JwtDecoder jwtDecoder) {
        FilterRegistrationBean<JwtIdentityRequestFilter> registration =
                new FilterRegistrationBean<>(new JwtIdentityRequestFilter(jwtDecoder));
        registration.setUrlPatterns(List.of("/*"));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 5);
        return registration;
    }
}

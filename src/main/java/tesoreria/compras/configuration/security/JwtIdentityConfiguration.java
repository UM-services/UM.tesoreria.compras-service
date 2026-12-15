package tesoreria.compras.configuration.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.security.oauth2.jwt.JwtDecoder;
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
            @Value("${app.security.issuer:tesoreria-core}") String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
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

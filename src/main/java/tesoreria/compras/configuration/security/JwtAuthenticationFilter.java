package tesoreria.compras.configuration.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String TOKEN_ATTRIBUTE = "jwt.token";
    private static final AntPathMatcher MATCHER = new AntPathMatcher();
    private static final List<String> PUBLIC_PATHS = List.of(
            "/actuator/health", "/actuator/health/**", "/error");

    private final JwtDecoder jwtDecoder;

    public JwtAuthenticationFilter(JwtDecoder jwtDecoder) {
        this.jwtDecoder = jwtDecoder;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (PUBLIC_PATHS.stream().anyMatch(pattern -> MATCHER.match(pattern, path))) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authorization == null || !authorization.startsWith("Bearer ")) {
                unauthorized(response);
                return;
            }
            String rawToken = authorization.substring(7);
            Jwt jwt = jwtDecoder.decode(rawToken);
            List<SimpleGrantedAuthority> authorities = new ArrayList<>();
            Object roles = jwt.getClaims().get("roles");
            if (roles instanceof Collection<?> collection) {
                for (Object role : collection) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                }
            }
            Object extraAuthorities = jwt.getClaims().get("authorities");
            if (extraAuthorities instanceof Collection<?> collection) {
                for (Object authority : collection) {
                    authorities.add(new SimpleGrantedAuthority(String.valueOf(authority)));
                }
            }
            var auth = new UsernamePasswordAuthenticationToken(jwt.getSubject(), null, authorities);
            SecurityContextHolder.getContext().setAuthentication(auth);
            request.setAttribute(TOKEN_ATTRIBUTE, rawToken);
            filterChain.doFilter(request, response);
        } catch (RuntimeException e) {
            SecurityContextHolder.clearContext();
            unauthorized(response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }


    private void unauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"error\":\"Unauthorized\",\"message\":\"Token requerido o inválido\"}");
    }
}

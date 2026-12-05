package br.com.maodeobra.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Segurança da API (spec 001 e spec 009).
 * <ul>
 *   <li>Sem sessão no servidor: cada requisição traz o token JWT no cabeçalho Authorization.</li>
 *   <li>O claim "perfil" do token vira a autoridade ROLE_CLIENTE ou ROLE_ADMIN.</li>
 *   <li>/api/admin/** só para ADMIN (RN-001-05, CA-001-06); o resto de /api/** exige login.</li>
 *   <li>Regras mais finas (por exemplo, "só CLIENTE cria cotação") ficam nos controllers,
 *       com {@code @PreAuthorize}, habilitado por {@link EnableMethodSecurity}.</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
public class SegurancaConfig {

    /** Nome do claim do JWT que carrega o perfil do usuário. */
    public static final String CLAIM_PERFIL = "perfil";

    private static final String[] ROTAS_PUBLICAS_AUTH = {
            "/api/auth/cadastro", "/api/auth/login", "/api/auth/refresh"
    };

    /** Página inicial (redireciona para o Swagger) e documentação da API. */
    private static final String[] ROTAS_DOCUMENTACAO = {
            "/", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**"
    };

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // API sem cookies de sessão: CSRF não se aplica a tokens no cabeçalho
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rotas -> rotas
                        .requestMatchers(HttpMethod.POST, ROTAS_PUBLICAS_AUTH).permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.GET, ROTAS_DOCUMENTACAO).permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(servidor -> servidor
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(conversorAutenticacaoJwt())));
        return http.build();
    }

    /** Converte o claim "perfil" (CLIENTE ou ADMIN) em ROLE_CLIENTE ou ROLE_ADMIN. */
    @Bean
    JwtAuthenticationConverter conversorAutenticacaoJwt() {
        JwtGrantedAuthoritiesConverter autoridades = new JwtGrantedAuthoritiesConverter();
        autoridades.setAuthoritiesClaimName(CLAIM_PERFIL);
        autoridades.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(autoridades);
        return conversor;
    }

    /** Senhas gravadas com BCrypt (RN-001-03). */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** CORS só para as origens configuradas; com a lista vazia, nenhuma origem externa é aceita. */
    @Bean
    CorsConfigurationSource corsConfigurationSource(CorsProperties propriedades) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(propriedades.origensPermitidas());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource origem = new UrlBasedCorsConfigurationSource();
        origem.registerCorsConfiguration("/api/**", cors);
        return origem;
    }
}

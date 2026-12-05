package br.com.maodeobra.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/**
 * Emissão e validação dos tokens JWT, assinados com HMAC-SHA256 (spec 001).
 * <p>
 * Quem emitir tokens com o {@link JwtEncoder} deve usar o cabeçalho
 * {@code JwsHeader.with(MacAlgorithm.HS256)} e o claim "iss" igual a {@link JwtProperties#emissor()}.
 */
@Configuration(proxyBeanMethods = false)
public class JwtConfig {

    public static final MacAlgorithm ALGORITMO = MacAlgorithm.HS256;

    @Bean
    SecretKey chaveJwt(JwtProperties propriedades) {
        return new SecretKeySpec(propriedades.segredoEmBytes(), "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey chaveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chaveJwt));
    }

    /** Confere assinatura, validade (exp/nbf) e emissor (iss) de cada token recebido. */
    @Bean
    JwtDecoder jwtDecoder(SecretKey chaveJwt, JwtProperties propriedades) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(chaveJwt)
                .macAlgorithm(ALGORITMO)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(propriedades.emissor()));
        return decoder;
    }
}

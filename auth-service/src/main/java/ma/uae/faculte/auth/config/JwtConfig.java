package ma.uae.faculte.auth.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Configuration
public class JwtConfig {
    @Bean
    RSAKey rsaKey(@Value("${auth.keys-dir}") String keysDirectory) throws Exception {
        Path directory = Path.of(keysDirectory);
        if (!Files.isRegularFile(directory.resolve("private.pem"))
                || !Files.isRegularFile(directory.resolve("public.pem"))) {
            throw new IllegalStateException("Générez d’abord la paire RSA locale avec GenerateKeys.java.");
        }

        var factory = KeyFactory.getInstance("RSA");
        var publicKey = (RSAPublicKey) factory.generatePublic(
                new X509EncodedKeySpec(readPem(directory.resolve("public.pem"), "PUBLIC KEY")));
        var privateKey = (RSAPrivateKey) factory.generatePrivate(
                new PKCS8EncodedKeySpec(readPem(directory.resolve("private.pem"), "PRIVATE KEY")));
        if (!publicKey.getModulus().equals(privateKey.getModulus())) {
            throw new IllegalStateException("Les deux fichiers PEM doivent appartenir à la même paire RSA.");
        }
        return new RSAKey.Builder(publicKey).privateKey(privateKey).keyID("faculte-key-1").build();
    }

    @Bean
    JwtEncoder jwtEncoder(RSAKey key) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
    }

    @Bean
    JwtDecoder jwtDecoder(RSAKey key, @Value("${auth.issuer}") String issuer) throws Exception {
        var decoder = NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }

    private static byte[] readPem(Path file, String type) throws Exception {
        String body = Files.readString(file)
                .replace("-----BEGIN " + type + "-----", "")
                .replace("-----END " + type + "-----", "");
        return Base64.getDecoder().decode(body.replaceAll("\\s", ""));
    }
}

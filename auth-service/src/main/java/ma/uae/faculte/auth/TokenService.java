package ma.uae.faculte.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class TokenService {
    private static final Duration ACCESS_DURATION = Duration.ofMinutes(15);
    private static final Duration REFRESH_DURATION = Duration.ofDays(7);

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final UserDetailsService users;
    private final String issuer;

    public TokenService(JwtEncoder encoder, JwtDecoder decoder, UserDetailsService users,
                        @Value("${auth.issuer}") String issuer) {
        this.encoder = encoder;
        this.decoder = decoder;
        this.users = users;
        this.issuer = issuer;
    }

    public TokenResponse issue(UserDetails user) {
        return new TokenResponse("Bearer", sign(user, "access", ACCESS_DURATION),
                sign(user, "refresh", REFRESH_DURATION), ACCESS_DURATION.toSeconds());
    }

    public TokenResponse refresh(String token) {
        try {
            Jwt jwt = decoder.decode(token);
            if (!"refresh".equals(jwt.getClaimAsString("type"))) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Un jeton de renouvellement est requis");
            }
            return issue(users.loadUserByUsername(jwt.getSubject()));
        } catch (JwtException | UsernameNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Jeton de renouvellement invalide");
        }
    }

    private String sign(UserDetails user, String type, Duration duration) {
        Instant issuedAt = Instant.now();
        List<String> roles = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(authority -> authority.replaceFirst("^ROLE_", ""))
                .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(user.getUsername())
                .audience(List.of("faculte-api"))
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(duration))
                .id(UUID.randomUUID().toString())
                .claim("roles", roles)
                .claim("type", type)
                .build();

        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public record TokenResponse(String tokenType, String accessToken, String refreshToken, long expiresIn) {
    }
}

package ma.uae.faculte.auth;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final TokenService tokens;
    private final RSAKey key;

    public AuthController(AuthenticationManager authenticationManager, TokenService tokens, RSAKey key) {
        this.authenticationManager = authenticationManager;
        this.tokens = tokens;
        this.key = key;
    }

    @PostMapping("/api/auth/login")
    public TokenService.TokenResponse login(@Valid @RequestBody LoginRequest request) {
        try {
            var credentials = UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password());
            var authentication = authenticationManager.authenticate(credentials);
            return tokens.issue((UserDetails) authentication.getPrincipal());
        } catch (BadCredentialsException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides");
        }
    }

    @PostMapping("/api/auth/refresh")
    public TokenService.TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return tokens.refresh(request.refreshToken());
    }

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> publicKeys() {
        return new JWKSet(key.toPublicJWK()).toJSONObject();
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }
}

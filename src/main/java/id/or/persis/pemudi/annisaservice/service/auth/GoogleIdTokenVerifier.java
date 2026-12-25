package id.or.persis.pemudi.annisaservice.service.auth;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 25/12/26
 * Time: 08.45
 */

/**
 * Memverifikasi ID token Google Identity Services: tanda tangan dari JWKS Google, penerbit Google, audience =
 * Client ID aplikasi, belum kedaluwarsa, dan email sudah diverifikasi Google. Mengembalikan email (huruf kecil).
 */
@Log4j2
@Component
public class GoogleIdTokenVerifier {

    static final String JWKS = "https://www.googleapis.com/oauth2/v3/certs";
    static final Set<String> PENERBIT = Set.of("accounts.google.com", "https://accounts.google.com");

    private final String clientId;
    private volatile JwtDecoder decoder;

    public GoogleIdTokenVerifier(@Value("${google.client-id:}") String clientId) {
        this.clientId = clientId == null ? "" : clientId.trim();
    }

    public boolean aktif() {
        return !clientId.isEmpty();
    }

    public String clientId() {
        return clientId;
    }

    /** Untuk uji: decoder dengan kunci sendiri. */
    void pakaiDecoder(JwtDecoder d) {
        this.decoder = d;
    }

    public String emailTerverifikasi(String credential) {
        if (!aktif()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "GOOGLE_NONAKTIF", "Login dengan Google belum diaktifkan.");
        }
        Jwt jwt;
        try {
            jwt = decoder().decode(credential);
        } catch (JwtException e) {
            log.warn("ID token Google ditolak: {}", e.getMessage());
            throw tidakSah();
        }
        Object verified = jwt.getClaim("email_verified");
        String email = jwt.getClaimAsString("email");
        if (email == null || email.isBlank() || !(Boolean.TRUE.equals(verified) || "true".equals(String.valueOf(verified)))) {
            throw tidakSah();
        }
        return email.trim().toLowerCase();
    }

    static OAuth2TokenValidatorResult cekKlaim(Jwt jwt, String clientId) {
        String iss = jwt.getClaimAsString("iss");
        if (iss == null || !PENERBIT.contains(iss)) {
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Penerbit bukan Google", null));
        }
        if (jwt.getAudience() == null || !jwt.getAudience().contains(clientId)) {
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Audience tidak cocok", null));
        }
        return OAuth2TokenValidatorResult.success();
    }

    private JwtDecoder decoder() {
        if (decoder == null) {
            synchronized (this) {
                if (decoder == null) {
                    NimbusJwtDecoder d = NimbusJwtDecoder.withJwkSetUri(JWKS).build();
                    d.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(),
                            jwt -> cekKlaim(jwt, clientId)));
                    decoder = d;
                }
            }
        }
        return decoder;
    }

    private static BusinessException tidakSah() {
        return new BusinessException(HttpStatus.UNAUTHORIZED, "GOOGLE_TIDAK_SAH", "Afwan, login Google tidak valid. Silakan coba lagi.");
    }
}

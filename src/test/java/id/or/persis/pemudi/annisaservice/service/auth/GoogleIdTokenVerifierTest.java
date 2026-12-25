package id.or.persis.pemudi.annisaservice.service.auth;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
class GoogleIdTokenVerifierTest {

    private static final String CLIENT = "123-uji.apps.googleusercontent.com";

    private static Jwt token(String iss, String aud, String email, Object verified) {
        Jwt.Builder b = Jwt.withTokenValue("t").header("alg", "RS256").issuer(iss).audience(List.of(aud))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).subject("g-1");
        if (email != null) {
            b.claim("email", email);
        }
        return b.claim("email_verified", verified).build();
    }

    @Test
    void klaimPenerbitDanAudienceDicek() {
        assertThat(GoogleIdTokenVerifier.cekKlaim(token("https://accounts.google.com", CLIENT, "a@b.test", true), CLIENT).hasErrors()).isFalse();
        assertThat(GoogleIdTokenVerifier.cekKlaim(token("accounts.google.com", CLIENT, "a@b.test", true), CLIENT).hasErrors()).isFalse();
        assertThat(GoogleIdTokenVerifier.cekKlaim(token("https://evil.test", CLIENT, "a@b.test", true), CLIENT).hasErrors()).isTrue();
        assertThat(GoogleIdTokenVerifier.cekKlaim(token("https://accounts.google.com", "aplikasi-lain", "a@b.test", true), CLIENT).hasErrors()).isTrue();
    }

    @Test
    void emailHarusTerverifikasiDanTokenSah() {
        GoogleIdTokenVerifier v = new GoogleIdTokenVerifier(CLIENT);
        v.pakaiDecoder(t -> switch (t) {
            case "ok" -> token("https://accounts.google.com", CLIENT, " Fulanah@Contoh.TEST ", true);
            case "belum" -> token("https://accounts.google.com", CLIENT, "x@contoh.test", false);
            case "tanpa-email" -> token("https://accounts.google.com", CLIENT, null, true);
            default -> throw new BadJwtException("tanda tangan salah");
        });
        assertThat(v.emailTerverifikasi("ok")).isEqualTo("fulanah@contoh.test");
        for (String t : List.of("belum", "tanpa-email", "palsu")) {
            assertThatThrownBy(() -> v.emailTerverifikasi(t))
                    .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        }
    }

    @Test
    void tanpaClientIdNonaktif() {
        GoogleIdTokenVerifier v = new GoogleIdTokenVerifier(" ");
        assertThat(v.aktif()).isFalse();
        assertThatThrownBy(() -> v.emailTerverifikasi("apa-saja")).hasMessageContaining("belum diaktifkan");
    }
}

package id.or.persis.pemudi.annisaservice.util;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;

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
 * Date: 22/12/26
 * Time: 06.10
 */
class AksesTest {

    private static Jwt jwt(List<String> roles, List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0001")
                .claim("roles", roles).claim("permissions", permissions).build();
    }

    @Test
    void superadminSelaluBoleh() {
        assertThat(Akses.boleh(jwt(List.of("superadmin"), List.of()), "masterpw.delete")).isTrue();
    }

    @Test
    void roleLainButuhPermissionPersis() {
        Jwt j = jwt(List.of("admin_pp"), List.of("masterpw.read", "masterpw.update"));
        assertThat(Akses.boleh(j, "masterpw.update")).isTrue();
        assertThat(Akses.boleh(j, "masterpw.delete")).isFalse();
        assertThat(Akses.boleh(j, "masterpd.update")).isFalse();
    }

    @Test
    void salahSatuPermissionBerawalanCukup() {
        Jwt j = jwt(List.of("admin_pc"), List.of("anggota.read_pc"));
        assertThat(Akses.bolehSalahSatu(j, "anggota.read_")).isTrue();
        assertThat(Akses.bolehSalahSatu(j, "anggota.update_")).isFalse();
        assertThat(Akses.bolehSalahSatu(jwt(List.of("superadmin"), List.of()), "anggota.update_")).isTrue();
        assertThat(Akses.bolehSalahSatu(null, "anggota.read_")).isFalse();
    }

    @Test
    void tanpaJwtDitolak() {
        assertThat(Akses.boleh(null, "otonom.read")).isFalse();
    }

    @Test
    void wajibMelempar403DenganPesan() {
        assertThatThrownBy(() -> Akses.wajib(jwt(List.of("anggota"), List.of()), "otonom.create"))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> {
                    BusinessException be = (BusinessException) e;
                    assertThat(be.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(be.getMessage()).isEqualTo(Akses.PESAN_DITOLAK);
                });
    }
}

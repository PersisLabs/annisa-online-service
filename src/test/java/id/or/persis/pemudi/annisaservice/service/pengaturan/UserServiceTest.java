package id.or.persis.pemudi.annisaservice.service.pengaturan;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.pengaturan.AksesRequest;
import id.or.persis.pemudi.annisaservice.dto.pengaturan.UserDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.23
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    CakupanAnggota cakupanAnggota;
    @Mock
    PasswordEncoder passwordEncoder;
    @InjectMocks
    UserService service;

    private static Jwt jwt(List<String> roles, List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0101")
                .claim("roles", roles).claim("permissions", permissions).build();
    }

    private static UserDto user(String npa, String pw, String pd, String pc) {
        return new UserDto("L1", npa, "Uji", "uji@example.com", null, null, null, pw, null, pd, null, pc, null,
                null, null, true, true, List.of("anggota"), null);
    }

    @Test
    void tanpaIzinDitolak() {
        assertThatThrownBy(() -> service.daftar(jwt(List.of("admin_pc"), List.of("anggota.read_pc"))))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> service.aturAkses(jwt(List.of("admin_pc"), List.of("users.read")), "L1",
                new AksesRequest(1, true))).isInstanceOf(BusinessException.class);
        verifyNoInteractions(jdbc);
    }

    @Test
    void roleAssignmentBolehMembacaDaftar() {
        org.mockito.Mockito.when(cakupanAnggota.dari(org.mockito.ArgumentMatchers.any()))
                .thenReturn(CakupanWilayah.builder().tingkat("PP").build());
        assertThatCode(() -> service.daftar(jwt(List.of("admin_pp"), List.of("role.assignment"))))
                .doesNotThrowAnyException();
    }

    @Test
    void roleTidakBolehLebihLuasDariPemberi() {
        Jwt adminPc = jwt(List.of("admin_pc"), List.of("users.update"));
        assertThatCode(() -> UserService.wajibBolehMemberi(adminPc, "admin_pc")).doesNotThrowAnyException();
        assertThatCode(() -> UserService.wajibBolehMemberi(adminPc, "tasykil_pj")).doesNotThrowAnyException();
        assertThatCode(() -> UserService.wajibBolehMemberi(adminPc, "anggota")).doesNotThrowAnyException();
        assertThatThrownBy(() -> UserService.wajibBolehMemberi(adminPc, "admin_pw")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> UserService.wajibBolehMemberi(jwt(List.of("admin_pp"), List.of()), "superadmin"))
                .isInstanceOf(BusinessException.class);
        assertThatCode(() -> UserService.wajibBolehMemberi(jwt(List.of("superadmin"), List.of()), "superadmin"))
                .doesNotThrowAnyException();
    }

    @Test
    void cakupanMengikutiHierarkiPc() {
        List<Object> isi = new ArrayList<>();
        assertThat(UserService.cakupanSql(CakupanWilayah.builder().tingkat("PD").pd("PD001").build(), "x", isi))
                .isEqualTo(" and c.kd_pd = ?");
        assertThat(UserService.cakupanSql(CakupanWilayah.builder().tingkat("PJ").pc("PC002").build(), "x", isi))
                .isEqualTo(" and a.pc = ?");
        assertThat(UserService.cakupanSql(CakupanWilayah.builder().tingkat("ANGGOTA").build(), "21.0101", isi))
                .isEqualTo(" and a.npa = ?");
        assertThat(UserService.cakupanSql(CakupanWilayah.builder().tingkat("PW").build(), "x", isi))
                .isEqualTo(" and d.kd_pw = ?");
        assertThat(isi).containsExactly("PD001", "PC002", "21.0101", "\u0000");
        assertThat(UserService.cakupanSql(CakupanWilayah.builder().tingkat("PP").build(), "x", isi)).isEmpty();
    }

    @Test
    void mencakup() {
        UserDto u = user("21.0200", "PW001", "PD001", "PC002");
        assertThat(UserService.mencakup(CakupanWilayah.builder().tingkat("PW").pw("PW001").build(), "x", u)).isTrue();
        assertThat(UserService.mencakup(CakupanWilayah.builder().tingkat("PD").pd("PD009").build(), "x", u)).isFalse();
        assertThat(UserService.mencakup(CakupanWilayah.builder().tingkat("PC").pc("").build(), "x", u)).isFalse();
        assertThat(UserService.mencakup(CakupanWilayah.builder().tingkat("ANGGOTA").build(), "21.0200", u)).isTrue();
        assertThat(UserService.mencakup(CakupanWilayah.builder().tingkat("PP").build(), "x", u)).isTrue();
    }
}

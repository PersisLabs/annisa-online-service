package id.or.persis.pemudi.annisaservice.service.pengaturan;

import id.or.persis.pemudi.annisaservice.dto.pengaturan.RoleRequest;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
class RoleServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @InjectMocks
    RoleService service;

    private static Jwt jwt(List<String> roles, List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0101")
                .claim("roles", roles).claim("permissions", permissions).build();
    }

    private static HttpStatus status(Throwable e) {
        return ((BusinessException) e).getHttpStatus();
    }

    @Test
    void daftarTanpaIzinDitolak() {
        assertThatThrownBy(() -> service.daftar(jwt(List.of("admin_pc"), List.of("anggota.read_pc"))))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.FORBIDDEN));
        verifyNoInteractions(jdbc);
    }

    @Test
    void bersihkanMenolakPermissionTakDikenal() {
        assertThatThrownBy(() -> RoleService.bersihkan(List.of("anggota.read_pc", "anggota.terbang", "DROP TABLE"), Set.of()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("anggota.terbang").hasMessageContaining("DROP TABLE");
    }

    @Test
    void bersihkanMempertahankanPermissionLamaDanMembuangDuplikat() {
        assertThat(RoleService.bersihkan(List.of("legacy.x", " dashboard.read ", "dashboard.read", ""), Set.of("legacy.x")))
                .containsExactly("legacy.x", "dashboard.read");
    }

    @Test
    void roleSuperadminTidakBisaDihapus() {
        when(jdbc.queryForList(anyString(), eq(String.class), eq(1))).thenReturn(List.of("superadmin"));
        assertThatThrownBy(() -> service.hapus(jwt(List.of("superadmin"), List.of()), 1))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(jdbc, never()).update(anyString(), (Object[]) org.mockito.ArgumentMatchers.any());
    }

    @Test
    void roleYangDipakaiTidakBisaDihapus() {
        when(jdbc.queryForList(anyString(), eq(String.class), eq(5))).thenReturn(List.of("admin_pc"));
        when(jdbc.queryForObject(anyString(), eq(Long.class), eq(5))).thenReturn(3L);
        assertThatThrownBy(() -> service.hapus(jwt(List.of("admin_pp"), List.of("role.delete")), 5))
                .hasMessageContaining("3 user");
    }

    @Test
    void permissionSuperadminTerkunci() {
        when(jdbc.queryForList(anyString(), eq(String.class), eq(1))).thenReturn(List.of("superadmin"));
        assertThatThrownBy(() -> service.aturPermission(jwt(List.of("superadmin"), List.of()), 1, List.of()))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void bukanSuperadminTidakBisaMengubahPermissionRoleSendiri() {
        when(jdbc.queryForList(anyString(), eq(String.class), eq(3))).thenReturn(List.of("admin_pp"));
        when(jdbc.queryForList(anyString(), eq(Integer.class), eq("21.0101"))).thenReturn(List.of(3));
        assertThatThrownBy(() -> service.aturPermission(jwt(List.of("admin_pp"), List.of("permission.update")), 3,
                List.of("users.delete")))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.FORBIDDEN));
        verify(jdbc, never()).update(eq("delete from t_permission_role where role_id = ?"), eq(3));
    }

    @Test
    void superadminHanyaBolehDiubahSuperadmin() {
        when(jdbc.queryForList(anyString(), eq(String.class), eq(1))).thenReturn(List.of("superadmin"));
        assertThatThrownBy(() -> service.ubah(jwt(List.of("admin_pp"), List.of("role.update")), 1,
                new RoleRequest("superadmin", "Super", null, true)))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> service.ubah(jwt(List.of("superadmin"), List.of()), 1,
                new RoleRequest("root", "Super", null, true)))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void katalogMemuatPermissionLama() {
        assertThat(KatalogPermission.SEMUA).contains("anggota.read_all", "tot.approve", "muktamar13.suara", "masterpj.delete");
    }
}

package id.or.persis.pemudi.annisaservice.service.auth;

import id.or.persis.pemudi.annisaservice.dto.auth.ChangePasswordRequest;
import id.or.persis.pemudi.annisaservice.dto.auth.LoginRequest;
import id.or.persis.pemudi.annisaservice.dto.auth.LoginResponse;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.entity.anggota.Login;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Wilayah;
import id.or.persis.pemudi.annisaservice.entity.user.Permission;
import id.or.persis.pemudi.annisaservice.entity.user.Role;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.user.LoginRepository;
import id.or.persis.pemudi.annisaservice.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 04.50
 */
class AuthServiceTest {

    private static final String NPA = "99.0001";
    private static final String SANDI = "sandi-uji-123";

    /** Cost rendah agar tes cepat; hash $2y$ meniru hasil Hash::make Laravel. */
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final LoginRepository repo = mock(LoginRepository.class);
    private final JwtUtil jwtUtil = new JwtUtil("kunci-uji-minimal-32-karakter-0123456789");
    private final GoogleIdTokenVerifier google = mock(GoogleIdTokenVerifier.class);
    private AuthService service;
    private Login login;

    @BeforeEach
    void setUp() {
        service = new AuthService(jwtUtil, repo, encoder, google);
        Wilayah pw = Wilayah.builder().kdPw("PW01").namaWilayah("Wilayah Uji").build();
        Anggota anggota = Anggota.builder().npa(NPA).nama("Anggota Uji").email("uji@example.test").pw(pw).build();
        anggota.setStatusHer("SUDAH_BAYAR");
        Role role = Role.builder().id(5).name("admin_pw").status(true).build();
        Set<Permission> perms = new HashSet<>();
        perms.add(Permission.builder().role(role).module("anggota").permission("read_pw").build());
        perms.add(Permission.builder().role(role).module("dashboard").permission("read").build());
        perms.add(Permission.builder().role(role).module("mutasi").permission("delete").deleted(true).build());
        role.setPermissions(perms);
        Role nonaktif = Role.builder().id(9).name("admin_pp").status(false).permissions(Set.of()).build();
        login = Login.builder()
                .anggota(anggota)
                .password(encoder.encode(SANDI).replaceFirst("^\\$2a", "\\$2y"))
                .statusAktif(1).emailConfirm(1)
                .roles(new HashSet<>(Set.of(role, nonaktif)))
                .build();
        when(repo.findByAnggotaNpa(NPA)).thenReturn(Optional.of(login));
    }

    @Test
    void loginBerhasilMembawaRolePermissionDanCakupan() {
        LoginResponse res = service.login(new LoginRequest(NPA, SANDI));
        assertThat(res.getAccessToken()).isNotBlank();
        assertThat(res.getRoles()).containsExactly("admin_pw");
        assertThat(res.getPermissions()).containsExactly("anggota.read_pw", "dashboard.read");
        assertThat(res.getWilayah().getTingkat()).isEqualTo("PW");
        assertThat(res.getWilayah().getPw()).isEqualTo("PW01");
        assertThat(jwtUtil.extractUsername(res.getAccessToken())).isEqualTo(NPA);
    }

    @Test
    void ingatSayaMemberiToken30Hari() {
        LoginResponse biasa = service.login(new LoginRequest(NPA, SANDI));
        LoginResponse ingat = service.login(new LoginRequest(NPA, SANDI, true));
        assertThat(biasa.getExpiresIn()).isEqualTo(3600L);
        assertThat(ingat.getExpiresIn()).isEqualTo(30L * 24 * 3600);
        long sisa = jwtUtil.extractExpiration(ingat.getAccessToken()).getTime() - System.currentTimeMillis();
        assertThat(sisa).isBetween(29L * 24 * 3600 * 1000, 30L * 24 * 3600 * 1000 + 1000);
    }

    @Test
    void kataSandiSalah401() {
        assertStatus(() -> service.login(new LoginRequest(NPA, "salah")), HttpStatus.UNAUTHORIZED);
    }

    @Test
    void npaTidakTerdaftar401() {
        when(repo.findByAnggotaNpa("00.0000")).thenReturn(Optional.empty());
        assertStatus(() -> service.login(new LoginRequest("00.0000", SANDI)), HttpStatus.UNAUTHORIZED);
    }

    @Test
    void akunNonaktifDitolakSetelahSandiBenar() {
        login.setStatusAktif(0);
        assertStatus(() -> service.login(new LoginRequest(NPA, SANDI)), HttpStatus.FORBIDDEN);
        // Sandi salah tetap 401 agar status akun tidak bocor.
        assertStatus(() -> service.login(new LoginRequest(NPA, "salah")), HttpStatus.UNAUTHORIZED);
    }

    @Test
    void belumAktivasi403() {
        login.setEmailConfirm(0);
        assertStatus(() -> service.login(new LoginRequest(NPA, SANDI)), HttpStatus.FORBIDDEN);
    }

    @Test
    void belumHeregistrasi403() {
        login.getAnggota().setStatusHer("BELUM_BAYAR");
        assertStatus(() -> service.login(new LoginRequest(NPA, SANDI)), HttpStatus.FORBIDDEN);
    }

    @Test
    void gantiKataSandi() {
        service.changePassword(NPA, new ChangePasswordRequest(SANDI, "sandi-baru-456"));
        assertThat(encoder.matches("sandi-baru-456", login.getPassword())).isTrue();
        verify(repo).save(login);
    }

    @Test
    void gantiKataSandiDenganSandiLamaSalah() {
        assertStatus(() -> service.changePassword(NPA, new ChangePasswordRequest("salah", "sandi-baru-456")),
                HttpStatus.BAD_REQUEST);
        assertStatus(() -> service.changePassword(NPA, new ChangePasswordRequest(SANDI, SANDI)),
                HttpStatus.BAD_REQUEST);
        verify(repo, never()).save(any());
    }

    private static void assertStatus(Runnable aksi, HttpStatus status) {
        assertThatThrownBy(aksi::run)
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> {
                    assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(status);
                    // GlobalException memakai getMessage() sebagai errors[0] yang dibaca frontend.
                    assertThat(e.getMessage()).isNotBlank();
                });
    }

    @Test
    void loginGoogleHanyaUntukEmailTerdaftar() {
        login.setEmail("Uji@Contoh.test");
        when(google.emailTerverifikasi("tok-ok")).thenReturn("uji@contoh.test");
        when(repo.findByEmailIgnoreCase("uji@contoh.test")).thenReturn(java.util.List.of(login));
        LoginResponse res = service.loginGoogle(new id.or.persis.pemudi.annisaservice.dto.auth.GoogleLoginRequest("tok-ok", true));
        assertThat(jwtUtil.extractUsername(res.getAccessToken())).isEqualTo(NPA);
        assertThat(res.getExpiresIn()).isGreaterThan(3600L);

        when(google.emailTerverifikasi("tok-lain")).thenReturn("orang.lain@contoh.test");
        when(repo.findByEmailIgnoreCase("orang.lain@contoh.test")).thenReturn(java.util.List.of());
        assertThatThrownBy(() -> service.loginGoogle(new id.or.persis.pemudi.annisaservice.dto.auth.GoogleLoginRequest("tok-lain", false)))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.getHttpStatus()).isEqualTo(org.springframework.http.HttpStatus.UNAUTHORIZED);
                    assertThat(e.getMessage()).contains("belum terdaftar");
                });
    }

    @Test
    void loginGoogleDitolakBilaEmailGandaAtauAkunNonaktif() {
        when(google.emailTerverifikasi("tok-ganda")).thenReturn("ganda@contoh.test");
        when(repo.findByEmailIgnoreCase("ganda@contoh.test")).thenReturn(java.util.List.of(login, Login.builder().build()));
        assertThatThrownBy(() -> service.loginGoogle(new id.or.persis.pemudi.annisaservice.dto.auth.GoogleLoginRequest("tok-ganda", false)))
                .hasMessageContaining("belum terdaftar");

        login.setStatusAktif(0);
        when(google.emailTerverifikasi("tok-nonaktif")).thenReturn("uji@contoh.test");
        when(repo.findByEmailIgnoreCase("uji@contoh.test")).thenReturn(java.util.List.of(login));
        assertThatThrownBy(() -> service.loginGoogle(new id.or.persis.pemudi.annisaservice.dto.auth.GoogleLoginRequest("tok-nonaktif", false)))
                .hasMessageContaining("sudah tidak aktif");
    }
}

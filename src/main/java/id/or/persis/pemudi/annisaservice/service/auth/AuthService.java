package id.or.persis.pemudi.annisaservice.service.auth;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.auth.ChangePasswordRequest;
import id.or.persis.pemudi.annisaservice.dto.auth.GoogleLoginRequest;
import id.or.persis.pemudi.annisaservice.dto.auth.LoginRequest;
import id.or.persis.pemudi.annisaservice.dto.auth.LoginResponse;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.entity.anggota.Login;
import id.or.persis.pemudi.annisaservice.entity.user.Role;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.user.LoginRepository;
import id.or.persis.pemudi.annisaservice.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Authentication Service
 * <p>
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 09/10/25
 * Time: 15.50
 */
@Service
@RequiredArgsConstructor
@Log4j2
public class AuthService {

    static final String PESAN_SALAH = "Afwan, NPA atau kata sandi salah. Silakan hubungi admin bila ada kendala.";
    static final String PESAN_NONAKTIF = "Afwan, akun ukhti sudah tidak aktif.";
    static final String PESAN_BELUM_AKTIVASI =
            "Afwan, ukhti belum melakukan aktivasi akun. Silakan cek email ukhti dan lakukan aktivasi.";
    static final String PESAN_GOOGLE_TIDAK_TERDAFTAR =
            "Afwan, akun Google %s belum terdaftar di Annisa Online. Silakan masuk dengan NPA atau hubungi admin.";
    static final String PESAN_BELUM_HER =
            "Afwan, ukhti belum melakukan heregistrasi. Silakan lakukan heregistrasi terlebih dahulu.";

    private final JwtUtil jwtUtil;
    private final LoginRepository loginRepository;
    private final PasswordEncoder passwordEncoder;
    private final GoogleIdTokenVerifier googleVerifier;

    /** Hash pengganti agar waktu respons NPA tak terdaftar sama dengan kata sandi salah. */
    private volatile String dummyHash;

    private String dummyHash() {
        if (dummyHash == null) {
            dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
        }
        return dummyHash;
    }

    /**
     * Login dengan NPA dan kata sandi. Urutan pemeriksaan sama dengan LoginController Laravel:
     * kata sandi dulu, baru status akun, aktivasi email, dan heregistrasi.
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Login login = loginRepository.findByAnggotaNpa(request.getNpa().trim()).orElse(null);
        String hash = login != null ? login.getPassword() : dummyHash();
        boolean cocok = passwordEncoder.matches(request.getPassword(), hash);
        if (login == null || !cocok) {
            log.warn("Login gagal untuk NPA {}", request.getNpa());
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", PESAN_SALAH);
        }
        return terbitkan(login, Boolean.TRUE.equals(request.getRememberMe()));
    }

    /**
     * Login dengan Google: hanya bila email Google (sudah diverifikasi Google) cocok dengan email login atau email
     * data anggota dari tepat satu akun terdaftar. Selain itu ditolak. Pemeriksaan status akun sama dengan login NPA.
     */
    @Transactional(readOnly = true)
    public LoginResponse loginGoogle(GoogleLoginRequest request) {
        String email = googleVerifier.emailTerverifikasi(request.credential());
        List<Login> cocok = loginRepository.cariUntukGoogle(email);
        if (cocok.size() != 1) {
            log.warn("Login Google ditolak: {} akun cocok untuk email ber-domain {}", cocok.size(), email.substring(email.indexOf('@') + 1));
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "GOOGLE_TIDAK_TERDAFTAR", PESAN_GOOGLE_TIDAK_TERDAFTAR.formatted(email));
        }
        Login login = cocok.getFirst();
        log.info("Login Google berhasil untuk NPA {}", login.getAnggota().getNpa());
        return terbitkan(login, Boolean.TRUE.equals(request.rememberMe()));
    }

    /** Client ID Google untuk tombol di halaman login; kosong = login Google nonaktif. */
    public String googleClientId() {
        return googleVerifier.clientId();
    }

    private LoginResponse terbitkan(Login login, boolean ingat) {
        if (!Objects.equals(login.getStatusAktif(), 1)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "AKUN_NONAKTIF", PESAN_NONAKTIF);
        }
        if (!Objects.equals(login.getEmailConfirm(), 1)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "BELUM_AKTIVASI", PESAN_BELUM_AKTIVASI);
        }
        if ("BELUM_BAYAR".equals(login.getAnggota().getStatusHer())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "BELUM_HEREGISTRASI", PESAN_BELUM_HER);
        }

        LoginResponse profil = profil(login);
        profil.setAccessToken(jwtUtil.generateToken(profil.getNpa(), profil.getRoles(), profil.getPermissions(), ingat));
        profil.setTokenType("Bearer");
        profil.setExpiresIn(jwtUtil.getExpirationTime(ingat));
        profil.setLoginAt(LocalDateTime.now());
        return profil;
    }

    /** Profil sesi user yang sedang login (tanpa token). */
    @Transactional(readOnly = true)
    public LoginResponse me(String npa) {
        return profil(cariLogin(npa));
    }

    @Transactional
    public void changePassword(String npa, ChangePasswordRequest request) {
        Login login = cariLogin(npa);
        if (!passwordEncoder.matches(request.getOldPassword(), login.getPassword())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PASSWORD_LAMA_SALAH", "Kata sandi lama salah.");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PASSWORD_SAMA",
                    "Kata sandi baru harus berbeda dari kata sandi lama.");
        }
        login.setPassword(passwordEncoder.encode(request.getNewPassword()));
        loginRepository.save(login);
        log.info("Kata sandi NPA {} diganti", npa);
    }

    private Login cariLogin(String npa) {
        return loginRepository.findByAnggotaNpa(npa)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND",
                        "Sesi tidak valid, silakan login kembali."));
    }

    LoginResponse profil(Login login) {
        Anggota a = login.getAnggota();
        Set<Role> semuaRole = login.getRoles() == null ? Set.of() : login.getRoles();
        List<Role> aktif = semuaRole.stream().filter(r -> r.isStatus() && !r.isDeleted()).toList();
        List<String> roles = aktif.stream().map(Role::getName).sorted().toList();
        List<String> permissions = aktif.stream()
                .filter(r -> r.getPermissions() != null)
                .flatMap(r -> r.getPermissions().stream())
                .filter(p -> !p.isDeleted())
                .map(p -> p.getModule() + "." + p.getPermission())
                .distinct()
                .sorted()
                .toList();

        CakupanWilayah wilayah = CakupanResolver.resolve(roles, new CakupanResolver.Asal(
                a.getNpa(),
                a.getPw() != null ? a.getPw().getKdPw() : null,
                a.getPw() != null ? a.getPw().getNamaWilayah() : null,
                a.getPd() != null ? a.getPd().getKdPd() : null,
                a.getPd() != null ? a.getPd().getNamaPd() : null,
                a.getPc() != null ? a.getPc().getKdPc() : null,
                a.getPc() != null ? a.getPc().getNamaPc() : null,
                a.getPj(),
                a.getNamaPj()));

        return LoginResponse.builder()
                .npa(a.getNpa())
                .nama(a.getNama())
                .email(a.getEmail())
                .roles(roles)
                .permissions(permissions)
                .wilayah(wilayah)
                .build();
    }
}

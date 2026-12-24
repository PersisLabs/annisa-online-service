package id.or.persis.pemudi.annisaservice.service.pengaturan;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.pengaturan.AksesRequest;
import id.or.persis.pemudi.annisaservice.dto.pengaturan.UserDto;
import id.or.persis.pemudi.annisaservice.dto.pengaturan.UserUbahRequest;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.auth.CakupanResolver;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
/**
 * Akun login anggota (pengganti DataUserController & UserManagementController Laravel). Daftar dibatasi cakupan
 * wilayah lewat hierarki PC anggota, seperti aplikasi lama.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private static final String PILIH = "select l.id_login, a.npa, a.nama_lengkap, l.email, a.no_telpon, ds.nama nama_desa,"
            + " a.alamat, w.kd_pw, w.nama_pw, d.kd_pd, d.nama_pd, c.kd_pc, c.nama_pc, a.pj, a.nama_pj,"
            + " l.email_confirm, l.status_aktif, a.foto from t_login l join t_anggota a on a.npa = l.npa"
            + " left join t_pc c on c.kd_pc = a.pc left join t_pd d on d.kd_pd = c.kd_pd"
            + " left join t_pw w on w.kd_pw = d.kd_pw left join t_desa ds on ds.id = a.desa"
            + " where a.deleted_at is null";

    /** Halaman Role Assignment (/role-user) memakai permission ini. */
    static final String IZIN_ASSIGNMENT = "role.assignment";

    private final JdbcTemplate jdbc;
    private final CakupanAnggota cakupanAnggota;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserDto> daftar(Jwt jwt) {
        wajibSalahSatu(jwt, "users.read", IZIN_ASSIGNMENT);
        List<Object> isi = new ArrayList<>();
        String where = cakupanSql(cakupanAnggota.dari(jwt), jwt.getSubject(), isi);
        return ambil(PILIH + where + " order by a.nama_lengkap", isi.toArray());
    }

    public UserDto ubah(Jwt jwt, String id, UserUbahRequest req) {
        Akses.wajib(jwt, "users.update");
        UserDto u = target(jwt, id);
        String email = req.email() == null || req.email().isBlank() ? null : req.email().trim();
        String password = req.password() == null || req.password().isEmpty() ? null : req.password();
        Timestamp sekarang = Timestamp.valueOf(LocalDateTime.now());
        if (email != null && !email.equalsIgnoreCase(u.email())) {
            Long dipakai = jdbc.queryForObject("select count(*) from t_login where email = ? and id_login <> ?",
                    Long.class, email, id);
            if (dipakai != null && dipakai > 0) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "EMAIL_DIPAKAI", "Email sudah dipakai akun lain.");
            }
            jdbc.update("update t_login set email = ?, updated_at = ? where id_login = ?", email, sekarang, id);
        }
        if (password != null) {
            jdbc.update("update t_login set password = ?, updated_at = ? where id_login = ?",
                    passwordEncoder.encode(password), sekarang, id);
        }
        return cari(id);
    }

    /** Ganti role (satu role, seperti syncRoles) dan status aktif akun. */
    public UserDto aturAkses(Jwt jwt, String id, AksesRequest req) {
        wajibSalahSatu(jwt, "users.update", IZIN_ASSIGNMENT);
        UserDto u = target(jwt, id);
        if (u.npa().equals(jwt.getSubject())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AKSES_SENDIRI",
                    "Hak akses akun sendiri tidak dapat diubah. Minta admin lain untuk mengubahnya.");
        }
        Map<String, Object> role = jdbc.queryForList("select name, status_aktif from t_role where id_role = ? and deleted = 0",
                req.roleId()).stream().findFirst().orElseThrow(() ->
                new BusinessException(HttpStatus.BAD_REQUEST, "ROLE_NOT_FOUND", "Role tidak ditemukan."));
        String namaRole = String.valueOf(role.get("name"));
        if (!aktif(role.get("status_aktif"))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ROLE_NONAKTIF", "Role " + namaRole + " sedang nonaktif.");
        }
        wajibBolehMemberi(jwt, namaRole);
        jdbc.update("delete from t_role_user where user_id = ?", id);
        jdbc.update("insert into t_role_user (role_id, user_id) values (?, ?)", req.roleId(), id);
        jdbc.update("update t_login set status_aktif = ?, updated_at = ? where id_login = ?",
                req.aktif() ? 1 : 0, Timestamp.valueOf(LocalDateTime.now()), id);
        return cari(id);
    }

    /** Hapus akun login (data anggota tetap ada), seperti DataUserController@destroy. */
    public void hapus(Jwt jwt, String id) {
        Akses.wajib(jwt, "users.delete");
        UserDto u = target(jwt, id);
        if (u.npa().equals(jwt.getSubject())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AKUN_SENDIRI", "Akun sendiri tidak dapat dihapus.");
        }
        jdbc.update("delete from t_role_user where user_id = ?", id);
        jdbc.update("delete from t_login where id_login = ?", id);
    }

    /** Akun yang akan diubah: harus ada, dalam cakupan, dan role-nya tidak lebih tinggi dari pengubah. */
    private UserDto target(Jwt jwt, String id) {
        UserDto u = cari(id);
        if (!mencakup(cakupanAnggota.dari(jwt), jwt.getSubject(), u)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "DI_LUAR_CAKUPAN", "Afwan, akun ini di luar cakupan wilayah ukhti.");
        }
        for (String r : u.roles()) {
            wajibBolehMemberi(jwt, r);
        }
        return u;
    }

    /**
     * Role superadmin hanya bisa diberikan/dicabut superadmin, dan role lain tidak boleh lebih luas dari tingkat
     * pemberi (mis. admin PC tidak bisa membuat admin PW).
     */
    static void wajibBolehMemberi(Jwt jwt, String namaRole) {
        if (RoleService.superadmin(jwt)) {
            return;
        }
        if (RoleService.SUPERADMIN.equals(namaRole)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Hanya superadmin yang dapat mengelola akun superadmin.");
        }
        List<String> roles = jwt.getClaimAsStringList("roles");
        String pemberi = CakupanResolver.tingkat(roles == null ? List.of() : roles);
        if (CakupanResolver.lebihLuas(CakupanResolver.tingkatRole(namaRole), pemberi)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Afwan, role " + namaRole + " lebih tinggi dari tingkat ukhti.");
        }
    }

    private static void wajibSalahSatu(Jwt jwt, String a, String b) {
        if (!Akses.boleh(jwt, b)) {
            Akses.wajib(jwt, a);
        }
    }

    static String cakupanSql(CakupanWilayah c, String npa, List<Object> isi) {
        String t = c == null || c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        return switch (t) {
            case CakupanResolver.PP -> "";
            case CakupanResolver.PW -> {
                isi.add(kode(c.getPw()));
                yield " and d.kd_pw = ?";
            }
            case CakupanResolver.PD -> {
                isi.add(kode(c.getPd()));
                yield " and c.kd_pd = ?";
            }
            case CakupanResolver.PC, CakupanResolver.PJ -> {
                isi.add(kode(c.getPc()));
                yield " and a.pc = ?";
            }
            default -> {
                isi.add(npa);
                yield " and a.npa = ?";
            }
        };
    }

    static boolean mencakup(CakupanWilayah c, String npa, UserDto u) {
        String t = c == null || c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        return switch (t) {
            case CakupanResolver.PP -> true;
            case CakupanResolver.PW -> sama(c.getPw(), u.pw());
            case CakupanResolver.PD -> sama(c.getPd(), u.pd());
            case CakupanResolver.PC, CakupanResolver.PJ -> sama(c.getPc(), u.pc());
            default -> Objects.equals(npa, u.npa());
        };
    }

    private UserDto cari(String id) {
        List<UserDto> hasil = ambil(PILIH + " and l.id_login = ?", new Object[]{id});
        if (hasil.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Akun tidak ditemukan.");
        }
        return hasil.getFirst();
    }

    private List<UserDto> ambil(String sql, Object[] isi) {
        Map<String, List<String>> roles = new HashMap<>();
        jdbc.query("select ru.user_id, r.name from t_role_user ru join t_role r on r.id_role = ru.role_id"
                + " where r.deleted = 0 order by r.name", rs -> {
            roles.computeIfAbsent(rs.getString("user_id"), k -> new ArrayList<>()).add(rs.getString("name"));
        });
        RowMapper<UserDto> baris = (rs, i) -> new UserDto(rs.getString("id_login"), rs.getString("npa"),
                rs.getString("nama_lengkap"), rs.getString("email"), rs.getString("no_telpon"), rs.getString("nama_desa"),
                rs.getString("alamat"), rs.getString("kd_pw"), rs.getString("nama_pw"), rs.getString("kd_pd"),
                rs.getString("nama_pd"), rs.getString("kd_pc"), rs.getString("nama_pc"), rs.getString("pj"),
                rs.getString("nama_pj"), rs.getInt("email_confirm") == 1, rs.getInt("status_aktif") == 1,
                List.copyOf(roles.getOrDefault(rs.getString("id_login"), List.of())), rs.getString("foto"));
        return jdbc.query(sql, baris, isi);
    }

    private static boolean aktif(Object v) {
        if (v instanceof Boolean b) {
            return b;
        }
        return v instanceof Number n && n.intValue() != 0;
    }

    private static boolean sama(String a, String b) {
        return a != null && !a.isBlank() && a.equals(b);
    }

    private static String kode(String v) {
        return v == null || v.isBlank() ? "\u0000" : v;
    }
}

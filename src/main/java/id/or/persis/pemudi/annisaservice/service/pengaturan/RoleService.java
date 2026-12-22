package id.or.persis.pemudi.annisaservice.service.pengaturan;

import id.or.persis.pemudi.annisaservice.dto.pengaturan.RoleDto;
import id.or.persis.pemudi.annisaservice.dto.pengaturan.RoleRequest;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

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
/** Role & permission (pengganti RoleController Laravel). Role dihapus secara soft delete. */
@Service
@RequiredArgsConstructor
@Transactional
public class RoleService {

    static final String SUPERADMIN = "superadmin";
    /** Role baru langsung bisa membuka dashboard (halaman pertama setelah login). */
    static final List<String> PERMISSION_AWAL = List.of("dashboard.read");

    private final JdbcTemplate jdbc;

    @Transactional(readOnly = true)
    public List<RoleDto> daftar(Jwt jwt) {
        if (!Akses.bolehSalahSatu(jwt, "role.") && !Akses.bolehSalahSatu(jwt, "users.")) {
            Akses.wajib(jwt, "role.read");
        }
        Map<Integer, Set<String>> permissions = new HashMap<>();
        jdbc.query("select role_id, module, permission from t_permission_role where deleted = 0", rs -> {
            permissions.computeIfAbsent(rs.getInt("role_id"), k -> new TreeSet<>())
                    .add(rs.getString("module") + "." + rs.getString("permission"));
        });
        Map<Integer, Long> jumlahUser = new HashMap<>();
        jdbc.query("select ru.role_id, count(*) n from t_role_user ru join t_login l on l.id_login = ru.user_id"
                + " group by ru.role_id", rs -> {
            jumlahUser.put(rs.getInt("role_id"), rs.getLong("n"));
        });
        return jdbc.query("select id_role, name, display_name, description, status_aktif from t_role"
                        + " where deleted = 0 order by display_name",
                (rs, i) -> {
                    int id = rs.getInt("id_role");
                    return new RoleDto(id, rs.getString("name"), rs.getString("display_name"),
                            rs.getString("description"), rs.getBoolean("status_aktif"),
                            List.copyOf(permissions.getOrDefault(id, Set.of())), jumlahUser.getOrDefault(id, 0L));
                });
    }

    public RoleDto tambah(Jwt jwt, RoleRequest req) {
        Akses.wajib(jwt, "role.create");
        String name = req.name().trim();
        cekNamaUnik(name, null);
        KeyHolder key = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("insert into t_role (name, display_name, description,"
                    + " status_aktif, created_at, created_by, deleted) values (?, ?, ?, ?, ?, ?, 0)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            ps.setString(2, req.displayName().trim());
            ps.setString(3, kosongJadiNull(req.description()));
            ps.setBoolean(4, req.aktif() == null || req.aktif());
            ps.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(6, jwt.getSubject());
            return ps;
        }, key);
        int id = key.getKey().intValue();
        simpanPermission(id, PERMISSION_AWAL, jwt.getSubject());
        return cari(jwt, id);
    }

    public RoleDto ubah(Jwt jwt, int id, RoleRequest req) {
        Akses.wajib(jwt, "role.update");
        String lama = namaRole(id);
        String name = req.name().trim();
        boolean aktif = req.aktif() == null || req.aktif();
        if (SUPERADMIN.equals(lama)) {
            wajibSuperadmin(jwt, "Hanya superadmin yang dapat mengubah role superadmin.");
            if (!SUPERADMIN.equals(name) || !aktif) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "ROLE_TERKUNCI",
                        "Slug dan status role superadmin tidak dapat diubah.");
            }
        }
        cekNamaUnik(name, id);
        jdbc.update("update t_role set name = ?, display_name = ?, description = ?, status_aktif = ?, updated_at = ?,"
                        + " updated_by = ? where id_role = ?",
                name, req.displayName().trim(), kosongJadiNull(req.description()), aktif,
                Timestamp.valueOf(LocalDateTime.now()), jwt.getSubject(), id);
        return cari(jwt, id);
    }

    public void hapus(Jwt jwt, int id) {
        Akses.wajib(jwt, "role.delete");
        if (SUPERADMIN.equals(namaRole(id))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ROLE_TERKUNCI", "Role superadmin tidak dapat dihapus.");
        }
        Long dipakai = jdbc.queryForObject("select count(*) from t_role_user ru join t_login l on l.id_login = ru.user_id"
                + " where ru.role_id = ?", Long.class, id);
        if (dipakai != null && dipakai > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ROLE_DIPAKAI",
                    "Role masih dipakai " + dipakai + " user. Pindahkan user ke role lain terlebih dahulu.");
        }
        jdbc.update("update t_role set deleted = 1, status_aktif = 0, deleted_at = ?, deleted_by = ? where id_role = ?",
                Timestamp.valueOf(LocalDateTime.now()), jwt.getSubject(), id);
    }

    /** Ganti seluruh permission role, seperti RoleController@assign (hapus semua lalu tulis ulang). */
    public RoleDto aturPermission(Jwt jwt, int id, List<String> permissions) {
        Akses.wajib(jwt, "permission.update");
        if (SUPERADMIN.equals(namaRole(id))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ROLE_TERKUNCI",
                    "Superadmin selalu memiliki semua permission.");
        }
        if (!superadmin(jwt)) {
            List<Integer> milikSendiri = jdbc.queryForList("select ru.role_id from t_role_user ru"
                    + " join t_login l on l.id_login = ru.user_id where l.npa = ?", Integer.class, jwt.getSubject());
            if (milikSendiri.contains(id)) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "ROLE_SENDIRI",
                        "Permission role yang ukhti pakai sendiri hanya dapat diubah superadmin.");
            }
        }
        Set<String> lama = new TreeSet<>(jdbc.queryForList("select concat(module, '.', permission) from t_permission_role"
                + " where role_id = ? and deleted = 0", String.class, id));
        Set<String> baru = bersihkan(permissions, lama);
        jdbc.update("delete from t_permission_role where role_id = ?", id);
        simpanPermission(id, List.copyOf(baru), jwt.getSubject());
        return cari(jwt, id);
    }

    /**
     * Permission harus ada di katalog, kecuali yang memang sudah dimiliki role (data lama tetap dipertahankan).
     */
    static Set<String> bersihkan(List<String> permissions, Set<String> lama) {
        Set<String> hasil = new LinkedHashSet<>();
        List<String> tidakDikenal = new ArrayList<>();
        for (String p : permissions) {
            String k = p == null ? "" : p.trim();
            if (k.isEmpty()) {
                continue;
            }
            if (!k.matches("[a-z0-9_]+\\.[a-z0-9_]+") || (!KatalogPermission.SEMUA.contains(k) && !lama.contains(k))) {
                tidakDikenal.add(k);
            } else {
                hasil.add(k);
            }
        }
        if (!tidakDikenal.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PERMISSION_TIDAK_DIKENAL",
                    "Permission tidak dikenal: " + String.join(", ", tidakDikenal));
        }
        return hasil;
    }

    private void simpanPermission(int id, List<String> permissions, String oleh) {
        Timestamp sekarang = Timestamp.valueOf(LocalDateTime.now());
        List<Object[]> baris = permissions.stream().map(p -> {
            int titik = p.indexOf('.');
            return new Object[]{id, p.substring(0, titik), p.substring(titik + 1), sekarang, oleh};
        }).toList();
        if (!baris.isEmpty()) {
            jdbc.batchUpdate("insert into t_permission_role (role_id, module, permission, created_at, created_by, deleted)"
                    + " values (?, ?, ?, ?, ?, 0)", baris);
        }
    }

    private RoleDto cari(Jwt jwt, int id) {
        return daftar(jwt).stream().filter(r -> r.id() == id).findFirst()
                .orElseThrow(() -> tidakAda());
    }

    String namaRole(int id) {
        List<String> nama = jdbc.queryForList("select name from t_role where id_role = ? and deleted = 0", String.class, id);
        if (nama.isEmpty()) {
            throw tidakAda();
        }
        return nama.getFirst();
    }

    private void cekNamaUnik(String name, Integer kecuali) {
        Long ada = jdbc.queryForObject("select count(*) from t_role where name = ? and deleted = 0 and id_role <> ?",
                Long.class, name, kecuali == null ? -1 : kecuali);
        if (ada != null && ada > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ROLE_SUDAH_ADA", "Slug \"" + name + "\" sudah dipakai.");
        }
    }

    static boolean superadmin(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        return roles != null && roles.contains(SUPERADMIN);
    }

    static void wajibSuperadmin(Jwt jwt, String pesan) {
        if (!superadmin(jwt)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "FORBIDDEN", pesan);
        }
    }

    private static BusinessException tidakAda() {
        return new BusinessException(HttpStatus.NOT_FOUND, "ROLE_NOT_FOUND", "Role tidak ditemukan.");
    }

    private static String kosongJadiNull(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }
}

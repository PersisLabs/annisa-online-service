package id.or.persis.pemudi.annisaservice.service.anggota.riwayat;

import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.44
 */

/**
 * Riwayat anggota (keluarga, pendidikan, pekerjaan, keterampilan, organisasi, training, pengaderan) untuk
 * satu anggota. Pemilik data boleh membaca dan mengubah riwayatnya sendiri (kecuali pengaderan); pengurus
 * butuh {@code anggota.read_*} / {@code anggota.update_*} dan anggota harus dalam cakupan wilayahnya.
 * Hapus = soft delete. Tanggal di JSON memakai format ISO {@code yyyy-MM-dd}.
 */
@Log4j2
@Service
@Transactional
@RequiredArgsConstructor
public class RiwayatService {

    static final String IZIN_BACA = "anggota.read_";
    static final String IZIN_UBAH = "anggota.update_";

    private final JdbcTemplate jdbc;
    private final AnggotaRepository anggotaRepository;
    private final CakupanAnggota cakupanAnggota;

    @Transactional(readOnly = true)
    public List<Map<String, Object>> daftar(Jwt jwt, String npa, JenisRiwayat j) {
        return baris(j, bolehBaca(jwt, npa), " order by t." + j.urut.replace(", ", ", t."));
    }

    public Map<String, Object> tambah(Jwt jwt, String npa, JenisRiwayat j, Map<String, Object> body) {
        Anggota a = bolehUbah(jwt, npa, j);
        Map<Kolom, Object> nilai = bersihkan(j, body);
        cekRujukan(nilai);
        List<String> kolom = new ArrayList<>();
        List<Object> isi = new ArrayList<>();
        kolom.add("id_anggota");
        isi.add(a.getId());
        nilai.forEach((k, v) -> {
            kolom.add(k.kolom());
            isi.add(v);
        });
        if (j.audit) {
            Timestamp now = Timestamp.valueOf(LocalDateTime.now());
            String oleh = idLogin(jwt);
            kolom.addAll(List.of("created_at", "created_by", "updated_at", "updated_by", "deleted"));
            isi.addAll(List.of(now, oleh, now, oleh, false));
        }
        String sql = "insert into " + j.tabel + " (" + String.join(", ", kolom) + ") values ("
                + kolom.stream().map(c -> "?").collect(Collectors.joining(", ")) + ")";
        KeyHolder key = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < isi.size(); i++) {
                ps.setObject(i + 1, isi.get(i));
            }
            return ps;
        }, key);
        long id = Objects.requireNonNull(key.getKey(), "id baru").longValue();
        setelahUbah(j, a, false);
        return satu(j, a, id);
    }

    public Map<String, Object> ubah(Jwt jwt, String npa, JenisRiwayat j, long id, Map<String, Object> body) {
        Anggota a = bolehUbah(jwt, npa, j);
        Map<Kolom, Object> nilai = bersihkan(j, body);
        cekRujukan(nilai);
        List<String> set = new ArrayList<>();
        List<Object> isi = new ArrayList<>();
        nilai.forEach((k, v) -> {
            set.add(k.kolom() + " = ?");
            isi.add(v);
        });
        if (j.audit) {
            set.add("updated_at = ?");
            set.add("updated_by = ?");
            isi.add(Timestamp.valueOf(LocalDateTime.now()));
            isi.add(idLogin(jwt));
        }
        isi.add(id);
        isi.add(a.getId());
        int n = jdbc.update("update " + j.tabel + " set " + String.join(", ", set) + " where " + j.idKolom
                + " = ? and id_anggota = ? and deleted_at is null", isi.toArray());
        if (n == 0) {
            throw tidakAda(j);
        }
        setelahUbah(j, a, false);
        return satu(j, a, id);
    }

    public void hapus(Jwt jwt, String npa, JenisRiwayat j, long id) {
        Anggota a = bolehUbah(jwt, npa, j);
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        int n = j.audit
                ? jdbc.update("update " + j.tabel + " set deleted_at = ?, deleted = 1, deleted_by = ? where " + j.idKolom
                + " = ? and id_anggota = ? and deleted_at is null", now, idLogin(jwt), id, a.getId())
                : jdbc.update("update " + j.tabel + " set deleted_at = ? where " + j.idKolom
                + " = ? and id_anggota = ? and deleted_at is null", now, id, a.getId());
        if (n == 0) {
            throw tidakAda(j);
        }
        setelahUbah(j, a, true);
    }

    /** Data terhapus (sampah), terbaru dulu, dengan {@code dihapusPada}. Akses sama dengan mengubah riwayat. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> sampah(Jwt jwt, String npa, JenisRiwayat j) {
        Anggota a = bolehUbah(jwt, npa, j);
        return jdbc.query(sqlPilih(j).replace(" from " + j.tabel + " t", ", t.deleted_at as dihapus_pada from " + j.tabel + " t")
                + " where t.id_anggota = ? and t.deleted_at is not null order by t.deleted_at desc", (rs, i) -> {
            Map<String, Object> m = keMap(j, rs);
            Timestamp t = rs.getTimestamp("dihapus_pada");
            m.put("dihapusPada", t == null ? null : t.toLocalDateTime().withNano(0).toString());
            return m;
        }, a.getId());
    }

    /** Pulihkan data terhapus; pengaderan menghitung ulang level tafiq. */
    public Map<String, Object> pulihkan(Jwt jwt, String npa, JenisRiwayat j, long id) {
        Anggota a = bolehUbah(jwt, npa, j);
        int n = j.audit
                ? jdbc.update("update " + j.tabel + " set deleted_at = null, deleted = 0, deleted_by = null, updated_at = ?, updated_by = ? where "
                + j.idKolom + " = ? and id_anggota = ? and deleted_at is not null", Timestamp.valueOf(LocalDateTime.now()), idLogin(jwt), id, a.getId())
                : jdbc.update("update " + j.tabel + " set deleted_at = null where " + j.idKolom
                + " = ? and id_anggota = ? and deleted_at is not null", id, a.getId());
        if (n == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "RIWAYAT_TIDAK_ADA", "Data " + j.judul + " terhapus tidak ditemukan.");
        }
        setelahUbah(j, a, false);
        return satu(j, a, id);
    }

    // ------------------------------------------------------------------ akses

    private Anggota bolehBaca(Jwt jwt, String npa) {
        Anggota a = anggota(npa);
        if (!milikSendiri(jwt, a)) {
            Akses.wajibSalahSatu(jwt, IZIN_BACA);
            CakupanAnggota.wajibMencakup(cakupanAnggota.dari(jwt), a);
        }
        return a;
    }

    private Anggota bolehUbah(Jwt jwt, String npa, JenisRiwayat j) {
        Anggota a = anggota(npa);
        if (milikSendiri(jwt, a) && !j.pengurusSaja) {
            return a;
        }
        Akses.wajibSalahSatu(jwt, IZIN_UBAH);
        CakupanAnggota.wajibMencakup(cakupanAnggota.dari(jwt), a);
        return a;
    }

    private static boolean milikSendiri(Jwt jwt, Anggota a) {
        return jwt.getSubject() != null && jwt.getSubject().equalsIgnoreCase(a.getNpa());
    }

    private Anggota anggota(String npa) {
        return anggotaRepository.findByNpaAndDeletedAtIsNull(npa)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ANGGOTA_NOT_FOUND",
                        "Data anggota tidak ditemukan."));
    }

    /** Sama dengan auditor JPA: NPA pengguna yang login. */
    private static String idLogin(Jwt jwt) {
        return jwt.getSubject();
    }

    // ------------------------------------------------------------------ bantuan SQL

    private static String sqlPilih(JenisRiwayat j) {
        StringBuilder sb = new StringBuilder("select t.").append(j.idKolom).append(" as id");
        for (Kolom k : j.kolom) {
            sb.append(", t.").append(k.kolom());
            if (k.tipe() == Kolom.Tipe.RUJUKAN) {
                Kolom.Rujukan r = k.rujukan();
                sb.append(", (select m.").append(r.nama()).append(" from ").append(r.tabel()).append(" m where m.")
                        .append(r.id()).append(" = t.").append(k.kolom()).append(") as ").append(r.labelJson());
            }
        }
        return sb.append(" from ").append(j.tabel).append(" t").toString();
    }

    private Map<String, Object> satu(JenisRiwayat j, Anggota a, long id) {
        return baris(j, a, "").stream().filter(m -> Objects.equals(m.get("id"), id)).findFirst()
                .orElseThrow(() -> tidakAda(j));
    }

    private List<Map<String, Object>> baris(JenisRiwayat j, Anggota a, String urutan) {
        return jdbc.query(sqlPilih(j) + " where t.id_anggota = ? and t.deleted_at is null" + urutan, (rs, i) -> keMap(j, rs), a.getId());
    }

    private static Map<String, Object> keMap(JenisRiwayat j, java.sql.ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getLong("id"));
        for (Kolom k : j.kolom) {
            m.put(k.json(), keJson(k, rs.getObject(k.kolom())));
            if (k.tipe() == Kolom.Tipe.RUJUKAN) {
                m.put(k.rujukan().labelJson(), rs.getString(k.rujukan().labelJson()));
            }
        }
        return m;
    }

    private void cekRujukan(Map<Kolom, Object> nilai) {
        nilai.forEach((k, v) -> {
            if (k.tipe() != Kolom.Tipe.RUJUKAN || v == null) {
                return;
            }
            Integer ada = jdbc.queryForObject("select count(*) from " + k.rujukan().tabel() + " where "
                    + k.rujukan().id() + " = ?", Integer.class, v);
            if (ada == null || ada == 0) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "RUJUKAN_TIDAK_ADA",
                        "Pilihan " + k.label() + " tidak dikenal: " + v);
            }
        });
    }

    private static final String LEVEL_RIWAYAT = "(select max(case level_tafiq when 'PRAMARUF' then 0 when 'MARUF' then 1 "
            + "when 'PKP' then 2 when 'TAM' then 3 end) from t_anggota_tafiq where id_anggota = ? and deleted_at is null)";

    /**
     * Sinkronkan level pengaderan anggota dengan riwayatnya. Banyak anggota punya level tanpa riwayat (data lama),
     * jadi menambah/mengubah riwayat tidak pernah menurunkan level, dan menghapus hanya menghitung ulang bila
     * masih ada riwayat tersisa.
     */
    private void setelahUbah(JenisRiwayat j, Anggota a, boolean hapus) {
        if (j != JenisRiwayat.TAFIQ) {
            return;
        }
        String sql = hapus
                ? "update t_anggota set level_tafiq = coalesce(" + LEVEL_RIWAYAT + ", level_tafiq) where id_anggota = ?"
                : "update t_anggota set level_tafiq = greatest(level_tafiq, coalesce(" + LEVEL_RIWAYAT + ", 0)) where id_anggota = ?";
        jdbc.update(sql, a.getId(), a.getId());
    }

    private static BusinessException tidakAda(JenisRiwayat j) {
        return new BusinessException(HttpStatus.NOT_FOUND, "RIWAYAT_TIDAK_ADA", "Data " + j.judul + " tidak ditemukan.");
    }

    // ------------------------------------------------------------------ konversi & validasi

    /** Nilai database -> JSON. */
    static Object keJson(Kolom k, Object v) {
        if (v == null) {
            return null;
        }
        return switch (k.tipe()) {
            case TANGGAL -> v instanceof Date d ? d.toLocalDate().toString()
                    : v instanceof LocalDate ld ? ld.toString() : v.toString().substring(0, 10);
            case PILIHAN -> {
                String db = kunci(v.toString());
                yield k.pilihan().entrySet().stream().filter(e -> kunci(e.getValue()).equals(db))
                        .map(Map.Entry::getKey).findFirst().orElse(db);
            }
            case TAHUN, ANGKA, RUJUKAN -> {
                int n = ((Number) v).intValue();
                yield k.nolKosong() && n == 0 ? null : n;
            }
            case TEKS -> v.toString();
        };
    }

    /**
     * Validasi badan permintaan menjadi nilai database (semua kolom, kosong = null/0). Galat dikumpulkan
     * dalam satu pesan.
     */
    static Map<Kolom, Object> bersihkan(JenisRiwayat j, Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        Map<Kolom, Object> hasil = new LinkedHashMap<>();
        Map<String, Object> mentah = new LinkedHashMap<>();
        List<String> galat = new ArrayList<>();
        for (Kolom k : j.kolom) {
            Object v = b.get(k.json());
            boolean kosong = v == null || (v instanceof String s && s.isBlank());
            if (kosong) {
                if (k.wajib()) {
                    galat.add(k.label() + " wajib diisi");
                }
                hasil.put(k, k.nolKosong() ? 0 : null);
                continue;
            }
            try {
                Object db = keDb(k, v);
                hasil.put(k, db);
                mentah.put(k.json(), db);
            } catch (IllegalArgumentException e) {
                galat.add(e.getMessage());
            }
        }
        if (galat.isEmpty() && j.awal != null) {
            Object awal = mentah.get(j.awal);
            Object akhir = mentah.get(j.akhir);
            if (awal != null && akhir != null && banding(awal, akhir) > 0) {
                galat.add("periode berakhir sebelum dimulai");
            }
        }
        if (!galat.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "DATA_TIDAK_VALID",
                    "Data " + j.judul + " belum valid: " + String.join(", ", galat) + ".");
        }
        return hasil;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int banding(Object a, Object b) {
        return ((Comparable) a).compareTo(b);
    }

    private static Object keDb(Kolom k, Object v) {
        String s = v.toString().trim();
        return switch (k.tipe()) {
            case TEKS -> {
                if (s.length() > k.maks()) {
                    throw new IllegalArgumentException(k.label() + " maksimal " + k.maks() + " karakter");
                }
                yield s;
            }
            case TAHUN -> {
                int n = angka(k, s);
                if (n < 1900 || n > k.maks()) {
                    throw new IllegalArgumentException(k.label() + " harus tahun 1900–" + k.maks());
                }
                yield n;
            }
            case ANGKA -> {
                int n = angka(k, s);
                if (n < 0 || n > k.maks()) {
                    throw new IllegalArgumentException(k.label() + " harus 0–" + k.maks());
                }
                yield n;
            }
            case RUJUKAN -> angka(k, s);
            case TANGGAL -> {
                try {
                    yield Date.valueOf(LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s));
                } catch (DateTimeParseException e) {
                    throw new IllegalArgumentException(k.label() + " harus tanggal yyyy-MM-dd");
                }
            }
            case PILIHAN -> {
                String key = kunci(s);
                String db = k.pilihan().get(key);
                if (db == null) {
                    throw new IllegalArgumentException(k.label() + " harus salah satu dari "
                            + String.join(", ", k.pilihan().keySet()));
                }
                yield db;
            }
        };
    }

    private static int angka(Kolom k, String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(k.label() + " harus angka");
        }
    }

    private static String kunci(String s) {
        return s.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
    }
}

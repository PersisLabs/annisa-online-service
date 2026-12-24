package id.or.persis.pemudi.annisaservice.service.monografi;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.monografi.MonografiDto;
import id.or.persis.pemudi.annisaservice.dto.monografi.MonografiRequest;
import id.or.persis.pemudi.annisaservice.dto.monografi.SkemaMonografiDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.berkas.TujuanFoto;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.auth.CakupanResolver;
import id.or.persis.pemudi.annisaservice.service.monografi.SkemaMonografi.Kolom;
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

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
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
 * Date: 23/12/26
 * Time: 04.41
 */

/**
 * Monografi PW/PD/PC/PJ: satu baris t_monografi_* (profil & geografis) dan satu baris t_kejamiyyahan_* (pimpinan,
 * waktu ngantor, musyawarah, keanggotaan), disimpan bersama dalam satu transaksi. Kolom isian mengikuti
 * {@link SkemaMonografi}; struktur tabel mengikuti produksi.
 */
@Log4j2
@Service
@Transactional
@RequiredArgsConstructor
public class MonografiService {

    static final String KOSONG = "\u0000";
    private static final List<String> LABEL_WILAYAH = List.of("Provinsi", "Kota/kabupaten", "Kecamatan", "Desa");
    private static final List<String> TABEL_WILAYAH = List.of("t_provinsi", "t_kabupaten", "t_kecamatan", "t_desa");
    private static final List<String> INDUK_WILAYAH = List.of("", "provinsi_id", "kabupaten_id", "kecamatan_id");
    private static final List<String> TIPE_WAKTU = List.of("tanggal", "hijriah", "jam");

    /** Unit yang dimonografikan beserta kode induknya. */
    record Unit(String pw, String pd, String pc, String pj, String nama) {
    }

    record Periode(LocalDate mulai, LocalDate akhir) {
    }

    private final JdbcTemplate jdbc;
    private final CakupanAnggota cakupanAnggota;
    private final SkemaMonografi skema;

    // ------------------------------------------------------------------ baca

    @Transactional(readOnly = true)
    public SkemaMonografiDto skema(Jwt jwt, TingkatMonografi t) {
        Akses.wajib(jwt, t.izin("read"));
        return new SkemaMonografiDto(t.kode, skema.bagian(), kolomBerlaku(t));
    }

    @Transactional(readOnly = true)
    public List<MonografiDto> daftar(Jwt jwt, TingkatMonografi t) {
        Akses.wajib(jwt, t.izin("read"));
        List<Object> isi = new ArrayList<>();
        String w = cakupanSql(t, cakupanAnggota.dari(jwt), isi);
        List<Map<String, Object>> rows = jdbc.queryForList(sqlPilih(t) + " where m.deleted_at is null" + w
                + " order by m.start_periode desc, m.id desc", isi.toArray());
        Map<Long, Map<String, Object>> kej = kejamiyyahan(t, rows.stream().map(r -> id(r.get("id"))).toList());
        return rows.stream().map(r -> dto(t, r, kej.get(id(r.get("id"))))).toList();
    }

    @Transactional(readOnly = true)
    public MonografiDto detail(Jwt jwt, TingkatMonografi t, long id) {
        Akses.wajib(jwt, t.izin("read"));
        Map<String, Object> r = baris(t, cakupanAnggota.dari(jwt), id);
        return dto(t, r, kejamiyyahan(t, List.of(id)).get(id));
    }

    // ------------------------------------------------------------------ tulis

    public MonografiDto tambah(Jwt jwt, TingkatMonografi t, MonografiRequest req) {
        Akses.wajib(jwt, t.izin("create"));
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        Isian isian = siapkan(t, c, req, null, Map.of());
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());

        Map<String, Object> m = new LinkedHashMap<>(isian.induk());
        m.putAll(isian.monografi());
        m.put("start_periode", java.sql.Date.valueOf(isian.periode().mulai()));
        m.put("end_periode", java.sql.Date.valueOf(isian.periode().akhir()));
        m.put("created_at", now);
        m.put("updated_at", now);
        m.put("created_by", jwt.getSubject());
        m.put("updated_by", jwt.getSubject());
        long id = sisip(t.tabelMonografi(), m);

        Map<String, Object> k = new LinkedHashMap<>(isian.induk());
        k.put(t.kolomRujukan(), id);
        k.putAll(isian.kejamiyyahan());
        k.put("created_at", now);
        k.put("updated_at", now);
        sisip(t.tabelKejamiyyahan(), k);

        log.info("Monografi {} {} ditambahkan oleh {}", t.kode, id, jwt.getSubject());
        return dto(t, baris(t, c, id), kejamiyyahan(t, List.of(id)).get(id));
    }

    public MonografiDto ubah(Jwt jwt, TingkatMonografi t, long id, MonografiRequest req) {
        Akses.wajib(jwt, t.izin("update"));
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        Map<String, Object> lamaM = baris(t, c, id);
        Map<String, Object> lamaK = kejamiyyahan(t, List.of(id)).get(id);
        Isian isian = siapkan(t, c, req, id, dto(t, lamaM, lamaK).data());
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());

        Map<String, Object> m = new LinkedHashMap<>(isian.induk());
        m.putAll(isian.monografi());
        m.put("start_periode", java.sql.Date.valueOf(isian.periode().mulai()));
        m.put("end_periode", java.sql.Date.valueOf(isian.periode().akhir()));
        m.put("updated_at", now);
        m.put("updated_by", jwt.getSubject());
        perbarui(t.tabelMonografi(), m, "id = ? and deleted_at is null", id);

        Map<String, Object> k = new LinkedHashMap<>(isian.induk());
        k.putAll(isian.kejamiyyahan());
        k.put("updated_at", now);
        if (lamaK == null) {
            k.put(t.kolomRujukan(), id);
            k.put("created_at", now);
            sisip(t.tabelKejamiyyahan(), k);
        } else {
            perbarui(t.tabelKejamiyyahan(), k, "id = ?", id(lamaK.get("id")));
        }
        log.info("Monografi {} {} diubah oleh {}", t.kode, id, jwt.getSubject());
        return dto(t, baris(t, c, id), kejamiyyahan(t, List.of(id)).get(id));
    }

    public void hapus(Jwt jwt, TingkatMonografi t, long id) {
        Akses.wajib(jwt, t.izin("delete"));
        baris(t, cakupanAnggota.dari(jwt), id);
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        jdbc.update("update " + t.tabelMonografi() + " set deleted_at = ?, updated_by = ? where id = ? and deleted_at is null",
                now, jwt.getSubject(), id);
        jdbc.update("update " + t.tabelKejamiyyahan() + " set deleted_at = ? where " + t.kolomRujukan()
                + " = ? and deleted_at is null", now, id);
        log.info("Monografi {} {} dihapus oleh {}", t.kode, id, jwt.getSubject());
    }

    // ------------------------------------------------------------------ validasi

    /** Nilai siap simpan: kolom induk (unit, nama, wilayah) dipakai kedua tabel. */
    record Isian(Map<String, Object> induk, Map<String, Object> monografi, Map<String, Object> kejamiyyahan,
                 Periode periode) {
    }

    Isian siapkan(TingkatMonografi t, CakupanWilayah c, MonografiRequest req, Long id, Map<String, Object> lama) {
        Unit u = unit(t, req);
        if (!mencakup(t, c, u)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "DI_LUAR_CAKUPAN",
                    "Afwan, unit ini di luar cakupan wilayah ukhti.");
        }
        List<String> wilayah = wilayah(t, req);
        Periode p = periode(req.periodeMulai(), req.periodeAkhir());
        cekBentrok(t, u, p, id);

        Map<String, Object> masuk = req.data() == null ? Map.of() : req.data();
        Map<String, Object> mono = new LinkedHashMap<>();
        Map<String, Object> kej = new LinkedHashMap<>();
        List<String> galat = new ArrayList<>();
        for (Kolom k : kolomBerlaku(t)) {
            Object v = NilaiMonografi.simpan(k, k.opsi() == null ? List.of() : k.opsi(), masuk.get(k.kolom()),
                    lama.get(k.kolom()), galat);
            (k.diMonografi() ? mono : kej).put(k.kolom(), v);
        }
        if (!galat.isEmpty()) {
            throw salah("DATA_TIDAK_VALID", "Data monografi belum valid: " + String.join(" ", galat));
        }
        cekEmail(t, (String) mono.get("email"), id);

        Map<String, Object> induk = new LinkedHashMap<>();
        induk.put("kd_pw", u.pw());
        if (t.punyaPd()) {
            induk.put("kd_pd", u.pd());
        }
        if (t.punyaPc()) {
            induk.put("kd_pc", u.pc());
        }
        if (t == TingkatMonografi.PJ) {
            induk.put("kode_pj", u.pj());
        }
        if (t.kolomNama != null) {
            induk.put(t.kolomNama, u.nama());
        }
        for (int i = 0; i < t.kolomWilayah.size(); i++) {
            induk.put(t.kolomWilayah.get(i), wilayah.get(i));
        }
        return new Isian(induk, mono, kej, p);
    }

    Unit unit(TingkatMonografi t, MonografiRequest req) {
        String kode = bersih(req.kode());
        if (kode.isEmpty()) {
            throw salah("UNIT_WAJIB", (t == TingkatMonografi.PJ ? "Kode PJ" : t.name()) + " wajib diisi.");
        }
        return switch (t) {
            case PW -> {
                List<String> nama = jdbc.queryForList("select nama_pw from t_pw where kd_pw = ?", String.class, kode);
                if (nama.isEmpty()) {
                    throw salah("PW_TIDAK_ADA", "PW " + kode + " tidak ditemukan.");
                }
                yield new Unit(kode, null, null, null, nama.getFirst());
            }
            case PD -> {
                List<Map<String, Object>> r = jdbc.queryForList("select kd_pw, nama_pd from t_pd where kd_pd = ?", kode);
                if (r.isEmpty()) {
                    throw salah("PD_TIDAK_ADA", "PD " + kode + " tidak ditemukan.");
                }
                if (r.getFirst().get("kd_pw") == null) {
                    throw salah("PD_TANPA_INDUK", "PD " + kode + " belum terhubung ke PW di master jam'iyyah.");
                }
                yield new Unit((String) r.getFirst().get("kd_pw"), kode, null, null, (String) r.getFirst().get("nama_pd"));
            }
            case PC -> {
                Map<String, Object> induk = indukPc(kode);
                yield new Unit((String) induk.get("kd_pw"), (String) induk.get("kd_pd"), kode, null, null);
            }
            case PJ -> {
                String namaPj = bersih(req.namaPj());
                String pc = bersih(req.pc());
                if (kode.length() > 6) {
                    throw salah("KODE_PJ_TIDAK_VALID", "Kode PJ maksimal 6 karakter.");
                }
                if (namaPj.isEmpty() || namaPj.length() > 50) {
                    throw salah("NAMA_PJ_TIDAK_VALID", "Nama PJ wajib diisi, maksimal 50 karakter.");
                }
                if (pc.isEmpty()) {
                    throw salah("PC_WAJIB", "PC induk wajib dipilih.");
                }
                Map<String, Object> induk = indukPc(pc);
                yield new Unit((String) induk.get("kd_pw"), (String) induk.get("kd_pd"), pc, kode, namaPj);
            }
        };
    }

    private Map<String, Object> indukPc(String pc) {
        List<Map<String, Object>> r = jdbc.queryForList(
                "select c.kd_pd, d.kd_pw from t_pc c left join t_pd d on d.kd_pd = c.kd_pd where c.kd_pc = ?", pc);
        if (r.isEmpty()) {
            throw salah("PC_TIDAK_ADA", "PC " + pc + " tidak ditemukan.");
        }
        if (r.getFirst().get("kd_pw") == null) {
            throw salah("PC_TANPA_INDUK", "PC " + pc + " belum terhubung ke PD/PW di master jam'iyyah.");
        }
        return r.getFirst();
    }

    /** Kode wilayah administratif berjenjang; tiap kode harus anak dari kode sebelumnya. */
    List<String> wilayah(TingkatMonografi t, MonografiRequest req) {
        List<String> masuk = List.of(bersih(req.provinsi()), bersih(req.kota()), bersih(req.kecamatan()), bersih(req.desa()));
        List<String> nilai = new ArrayList<>();
        for (int i = 0; i < t.kolomWilayah.size(); i++) {
            String v = masuk.get(i);
            if (v.isEmpty()) {
                throw salah("WILAYAH_WAJIB", LABEL_WILAYAH.get(i) + " wajib diisi.");
            }
            int n = i == 0
                    ? hitung("select count(*) from t_provinsi where id = ?", v)
                    : hitung("select count(*) from " + TABEL_WILAYAH.get(i) + " where id = ? and " + INDUK_WILAYAH.get(i)
                    + " = ?", v, nilai.get(i - 1));
            if (n == 0) {
                throw salah("WILAYAH_TIDAK_VALID", LABEL_WILAYAH.get(i) + " tidak valid.");
            }
            nilai.add(v);
        }
        return nilai;
    }

    static Periode periode(String mulai, String akhir) {
        LocalDate m = tanggal(mulai, "Periode mulai");
        LocalDate a = tanggal(akhir, "Periode berakhir");
        if (a.isBefore(m)) {
            throw salah("PERIODE_TIDAK_VALID", "Periode berakhir harus sama dengan atau setelah periode mulai.");
        }
        return new Periode(m, a);
    }

    private static LocalDate tanggal(String s, String label) {
        String v = bersih(s);
        try {
            return LocalDate.parse(v.length() > 10 ? v.substring(0, 10) : v);
        } catch (DateTimeParseException e) {
            throw salah("PERIODE_TIDAK_VALID", label + " tidak valid. Silakan pilih ulang.");
        }
    }

    /**
     * Periode tidak boleh tumpang tindih dengan monografi aktif unit yang sama, dan tidak boleh sama persis dengan
     * monografi yang sudah dihapus (indeks unik produksi tetap mencakup baris terhapus).
     */
    private void cekBentrok(TingkatMonografi t, Unit u, Periode p, Long id) {
        List<Object> isi = new ArrayList<>();
        StringBuilder unit = new StringBuilder(t.kolomUnit + " = ?");
        isi.add(kodeUnit(t, u));
        if (t == TingkatMonografi.PJ) {
            unit.append(" and kd_pc = ?");
            isi.add(u.pc());
        }
        if (id != null) {
            unit.append(" and id <> ?");
            isi.add(id);
        }
        List<Object> aktif = new ArrayList<>(isi);
        aktif.add(java.sql.Date.valueOf(p.akhir()));
        aktif.add(java.sql.Date.valueOf(p.mulai()));
        if (hitung("select count(*) from " + t.tabelMonografi() + " where deleted_at is null and " + unit
                + " and start_periode <= ? and end_periode >= ?", aktif.toArray()) > 0) {
            throw salah("PERIODE_BENTROK", "Monografi " + t.name() + " ini pada periode yang sama sudah ada. "
                    + "Silakan pilih periode yang berbeda.");
        }
        List<Object> terhapus = new ArrayList<>(isi);
        terhapus.add(java.sql.Date.valueOf(p.mulai()));
        terhapus.add(java.sql.Date.valueOf(p.akhir()));
        if (hitung("select count(*) from " + t.tabelMonografi() + " where deleted_at is not null and " + unit
                + " and start_periode = ? and end_periode = ?", terhapus.toArray()) > 0) {
            throw salah("PERIODE_PERNAH_DIPAKAI", "Periode ini pernah dipakai monografi " + t.name()
                    + " yang sudah dihapus. Geser tanggal mulai atau berakhir sehari.");
        }
    }

    /** Email unik di tiap tabel monografi, termasuk baris yang sudah dihapus (indeks unik produksi). */
    private void cekEmail(TingkatMonografi t, String email, Long id) {
        if (email == null) {
            return;
        }
        int n = id == null
                ? hitung("select count(*) from " + t.tabelMonografi() + " where email = ?", email)
                : hitung("select count(*) from " + t.tabelMonografi() + " where email = ? and id <> ?", email, id);
        if (n > 0) {
            throw salah("EMAIL_SUDAH_DIPAKAI", "Email " + email + " sudah dipakai monografi " + t.name()
                    + " lain (termasuk yang sudah dihapus).");
        }
    }

    /** Kolom skema dengan opsi dari tabel master bila {@code sumberOpsi} diisi. */
    List<Kolom> kolomBerlaku(TingkatMonografi t) {
        return skema.kolom(t).stream().map(k -> {
            if (!"pendidikan".equals(k.sumberOpsi())) {
                return k;
            }
            List<String> opsi = jdbc.queryForList(
                    "select pendidikan from t_master_pendidikan where deleted = 0 order by id_tingkat_pendidikan", String.class);
            return new Kolom(k.kolom(), k.label(), k.tipe(), k.bagian(), k.tabel(), k.wajib(), k.maks(), k.min(),
                    k.kosong(), opsi.isEmpty() ? k.opsi() : opsi, k.sumberOpsi());
        }).toList();
    }

    // ------------------------------------------------------------------ cakupan

    static int levelUser(CakupanWilayah c) {
        String t = c == null || c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        return switch (t) {
            case CakupanResolver.PP -> 0;
            case CakupanResolver.PW -> 1;
            case CakupanResolver.PD -> 2;
            case CakupanResolver.PC -> 3;
            default -> 4;
        };
    }

    static boolean mencakup(TingkatMonografi t, CakupanWilayah c, Unit u) {
        int level = levelUser(c);
        if (level == 0) {
            return true;
        }
        return switch (Math.min(level, t.level)) {
            case 1 -> sama(c.getPw(), u.pw());
            case 2 -> sama(c.getPd(), u.pd());
            case 3 -> sama(c.getPc(), u.pc());
            default -> sama(c.getPc(), u.pc()) && sama(c.getPj(), u.pj());
        };
    }

    /** Filter tabel monografi (alias {@code m}); kode kosong di cakupan tidak mencocokkan apa pun. */
    static String cakupanSql(TingkatMonografi t, CakupanWilayah c, List<Object> isi) {
        int level = levelUser(c);
        if (level == 0) {
            return "";
        }
        return switch (Math.min(level, t.level)) {
            case 1 -> {
                isi.add(kode(c.getPw()));
                yield " and m.kd_pw = ?";
            }
            case 2 -> {
                isi.add(kode(c.getPd()));
                yield " and m.kd_pd = ?";
            }
            case 3 -> {
                isi.add(kode(c.getPc()));
                yield " and m.kd_pc = ?";
            }
            default -> {
                isi.add(kode(c.getPc()));
                isi.add(kode(c.getPj()));
                yield " and m.kd_pc = ? and m.kode_pj = ?";
            }
        };
    }

    // ------------------------------------------------------------------ bantuan SQL

    /** Kolom tanggal & jam dibaca sebagai teks agar nilai nol data lama (0000-00-00) tidak memicu galat JDBC. */
    private static String kolomPilih(String alias, Kolom k) {
        return TIPE_WAKTU.contains(k.tipe())
                ? "cast(" + alias + "." + k.kolom() + " as char) " + k.kolom()
                : alias + "." + k.kolom();
    }

    String sqlPilih(TingkatMonografi t) {
        List<String> kol = new ArrayList<>(List.of("m.id", "m.kd_pw"));
        if (t.punyaPd()) {
            kol.add("m.kd_pd");
        }
        if (t.punyaPc()) {
            kol.add("m.kd_pc");
        }
        if (t == TingkatMonografi.PJ) {
            kol.add("m.kode_pj");
        }
        if (t.kolomNama != null) {
            kol.add("m." + t.kolomNama);
        }
        t.kolomWilayah.forEach(w -> kol.add("m." + w));
        kol.add("cast(m.start_periode as char) start_periode");
        kol.add("cast(m.end_periode as char) end_periode");
        kol.add("m." + t.kolomFoto + " foto");
        kol.add("m.path_s3");
        skema.kolom(t).stream().filter(Kolom::diMonografi).forEach(k -> kol.add(kolomPilih("m", k)));

        StringBuilder j = new StringBuilder(" from " + t.tabelMonografi() + " m left join t_pw w on w.kd_pw = m.kd_pw");
        kol.add("w.nama_pw n_pw");
        if (t.punyaPd()) {
            kol.add("d.nama_pd n_pd");
            j.append(" left join t_pd d on d.kd_pd = m.kd_pd");
        }
        if (t.punyaPc()) {
            kol.add("c.nama_pc n_pc");
            j.append(" left join t_pc c on c.kd_pc = m.kd_pc");
        }
        for (int i = 0; i < t.kolomWilayah.size(); i++) {
            kol.add("w" + i + ".nama n_wilayah" + i);
            j.append(" left join ").append(TABEL_WILAYAH.get(i)).append(" w").append(i)
                    .append(" on w").append(i).append(".id = m.").append(t.kolomWilayah.get(i));
        }
        return "select " + String.join(", ", kol) + j;
    }

    /** Baris kejamiyyahan aktif per id monografi (bila ganda, yang terbaru). */
    Map<Long, Map<String, Object>> kejamiyyahan(TingkatMonografi t, List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        List<String> kol = new ArrayList<>(List.of("k.id", "k." + t.kolomRujukan() + " rujukan"));
        skema.kolom(t).stream().filter(k -> !k.diMonografi()).forEach(k -> kol.add(kolomPilih("k", k)));
        String tanda = ids.stream().map(x -> "?").collect(Collectors.joining(", "));
        Map<Long, Map<String, Object>> hasil = new HashMap<>();
        jdbc.queryForList("select " + String.join(", ", kol) + " from " + t.tabelKejamiyyahan() + " k where k.deleted_at is null and k."
                        + t.kolomRujukan() + " in (" + tanda + ") order by k.id", ids.toArray())
                .forEach(r -> hasil.put(id(r.get("rujukan")), r));
        return hasil;
    }

    /** Tujuan unggah foto: izin update & cakupan wilayah sama seperti ubah data. */
    @Transactional(readOnly = true)
    public TujuanFoto tujuanFoto(Jwt jwt, TingkatMonografi t, long id) {
        Akses.wajib(jwt, t.izin("update"));
        Map<String, Object> m = baris(t, cakupanAnggota.dari(jwt), id);
        String nama = switch (t) {
            case PW -> teks(m.get("nama_pw"), m.get("n_pw"));
            case PD -> teks(m.get("nama_pd"), m.get("n_pd"));
            case PC -> teks(m.get("n_pc"));
            case PJ -> teks(m.get("nama_pj"));
        };
        return new TujuanFoto("images/monografi/" + t.kode + "/", nama, kunciFoto(t, teks(m.get("foto"))));
    }

    /** Tujuan unggah SK: images/monografi/{tingkat}/sk/, kunci lama dari path_s3. */
    @Transactional(readOnly = true)
    public TujuanFoto tujuanSk(Jwt jwt, TingkatMonografi t, long id) {
        TujuanFoto f = tujuanFoto(jwt, t, id);
        Map<String, Object> m = baris(t, cakupanAnggota.dari(jwt), id);
        return new TujuanFoto(f.folder() + "sk/", f.dasarNama(), kunciSk(t, teks(m.get("path_s3"))));
    }

    /** Simpan nama berkas SK baru di kolom path_s3. */
    @Transactional
    public void simpanSk(Jwt jwt, TingkatMonografi t, long id, String sk) {
        jdbc.update("update " + t.tabelMonografi() + " set path_s3 = ?, updated_at = ?, updated_by = ? where id = ? and deleted_at is null",
                sk, Timestamp.valueOf(LocalDateTime.now()), jwt.getSubject(), id);
        log.info("SK monografi {} {} diganti oleh {}", t.kode, id, jwt.getSubject());
    }

    /** Kunci S3 SK seperti Laravel: images/monografi/{tingkat}/sk/{path_s3}; {@code null} bila kosong. */
    @Transactional(readOnly = true)
    public String kunciSk(Jwt jwt, TingkatMonografi t, long id) {
        Akses.wajib(jwt, t.izin("read"));
        return kunciSk(t, teks(baris(t, cakupanAnggota.dari(jwt), id).get("path_s3")));
    }

    static String kunciSk(TingkatMonografi t, String sk) {
        if (sk == null || sk.isBlank() || sk.contains("/") || sk.contains("..")) {
            return null;
        }
        return "images/monografi/" + t.kode + "/sk/" + sk;
    }

    /** Simpan nama berkas foto baru di kolom foto monografi. */
    @Transactional
    public void simpanFoto(Jwt jwt, TingkatMonografi t, long id, String foto) {
        jdbc.update("update " + t.tabelMonografi() + " set " + t.kolomFoto + " = ?, updated_at = ?, updated_by = ? where id = ? and deleted_at is null",
                foto, Timestamp.valueOf(LocalDateTime.now()), jwt.getSubject(), id);
        log.info("Foto monografi {} {} diganti oleh {}", t.kode, id, jwt.getSubject());
    }

    /** Kunci S3 foto seperti Laravel: images/monografi/{tingkat}/{foto}; {@code null} bila kosong / bawaan. */
    @Transactional(readOnly = true)
    public String kunciFoto(Jwt jwt, TingkatMonografi t, long id) {
        Akses.wajib(jwt, t.izin("read"));
        return kunciFoto(t, teks(baris(t, cakupanAnggota.dari(jwt), id).get("foto")));
    }

    static String kunciFoto(TingkatMonografi t, String foto) {
        if (foto == null || foto.isBlank() || "default.png".equals(foto) || foto.contains("/") || foto.contains("..")) {
            return null;
        }
        return "images/monografi/" + t.kode + "/" + foto;
    }

    private Map<String, Object> baris(TingkatMonografi t, CakupanWilayah c, long id) {
        List<Object> isi = new ArrayList<>();
        String w = cakupanSql(t, c, isi);
        isi.add(id);
        List<Map<String, Object>> r = jdbc.queryForList(sqlPilih(t) + " where m.deleted_at is null" + w + " and m.id = ?",
                isi.toArray());
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "MONOGRAFI_TIDAK_ADA",
                    "Data monografi tidak ditemukan atau di luar cakupan wilayah ukhti.");
        }
        return r.getFirst();
    }

    MonografiDto dto(TingkatMonografi t, Map<String, Object> m, Map<String, Object> k) {
        Map<String, Object> data = new LinkedHashMap<>();
        for (Kolom kol : skema.kolom(t)) {
            Map<String, Object> sumber = kol.diMonografi() ? m : k;
            data.put(kol.kolom(), sumber == null ? null : NilaiMonografi.baca(kol, sumber.get(kol.kolom())));
        }
        String nama = switch (t) {
            case PW -> teks(m.get("n_pw"), m.get("nama_pw"));
            case PD -> teks(m.get("n_pd"), m.get("nama_pd"));
            case PC -> teks(m.get("n_pc"));
            case PJ -> teks(m.get("nama_pj"));
        };
        List<String> wil = new ArrayList<>(Collections.nCopies(8, null));
        for (int i = 0; i < t.kolomWilayah.size(); i++) {
            wil.set(i * 2, teks(m.get(t.kolomWilayah.get(i))));
            wil.set(i * 2 + 1, teks(m.get("n_wilayah" + i)));
        }
        return new MonografiDto(id(m.get("id")), t.kode, teks(m.get(t.kolomUnit)), nama,
                teks(m.get("kd_pw")), teks(m.get("n_pw")),
                teks(m.get("kd_pd")), teks(m.get("n_pd")),
                teks(m.get("kd_pc")), teks(m.get("n_pc")),
                wil.get(0), wil.get(1), wil.get(2), wil.get(3), wil.get(4), wil.get(5), wil.get(6), wil.get(7),
                tanggalTeks(m.get("start_periode")), tanggalTeks(m.get("end_periode")),
                teks(m.get("foto")), teks(m.get("path_s3")), k != null, data);
    }

    private long sisip(String tabel, Map<String, Object> kolom) {
        List<Object> isi = new ArrayList<>(kolom.values());
        String sql = "insert into " + tabel + " (" + String.join(", ", kolom.keySet()) + ") values ("
                + kolom.keySet().stream().map(x -> "?").collect(Collectors.joining(", ")) + ")";
        KeyHolder key = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < isi.size(); i++) {
                ps.setObject(i + 1, isi.get(i));
            }
            return ps;
        }, key);
        return Objects.requireNonNull(key.getKey(), "id baru").longValue();
    }

    private void perbarui(String tabel, Map<String, Object> kolom, String syarat, Object id) {
        List<Object> isi = new ArrayList<>(kolom.values());
        isi.add(id);
        jdbc.update("update " + tabel + " set " + kolom.keySet().stream().map(x -> x + " = ?").collect(Collectors.joining(", "))
                + " where " + syarat, isi.toArray());
    }

    // ------------------------------------------------------------------ bantuan

    private static String kodeUnit(TingkatMonografi t, Unit u) {
        return switch (t) {
            case PW -> u.pw();
            case PD -> u.pd();
            case PC -> u.pc();
            case PJ -> u.pj();
        };
    }

    private static String tanggalTeks(Object v) {
        String s = teks(v);
        return s == null || s.length() < 10 ? s : s.substring(0, 10);
    }

    private static long id(Object v) {
        return ((Number) v).longValue();
    }

    private static String teks(Object... nilai) {
        for (Object v : nilai) {
            if (v != null && !v.toString().isBlank()) {
                return v.toString();
            }
        }
        return null;
    }

    private int hitung(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    static String bersih(String s) {
        return s == null ? "" : s.trim();
    }

    private static String kode(String v) {
        return v == null || v.isBlank() ? KOSONG : v;
    }

    private static boolean sama(String cakupan, String unit) {
        return cakupan != null && !cakupan.isBlank() && cakupan.equals(unit);
    }

    private static BusinessException salah(String kode, String pesan) {
        return new BusinessException(HttpStatus.BAD_REQUEST, kode, pesan);
    }
}

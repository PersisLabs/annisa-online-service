package id.or.persis.pemudi.annisaservice.service.performa;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.performa.PerformaDto;
import id.or.persis.pemudi.annisaservice.dto.performa.PerformaRequest;
import id.or.persis.pemudi.annisaservice.dto.performa.SoalDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.berkas.TujuanFoto;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.auth.CakupanResolver;
import id.or.persis.pemudi.annisaservice.service.performa.SoalPerforma.Isian;
import id.or.persis.pemudi.annisaservice.service.performa.SoalPerforma.Pilihan;
import id.or.persis.pemudi.annisaservice.service.performa.SoalPerforma.Soal;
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
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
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
 * Time: 03.45
 */

/**
 * Index Performa Jam'iyyah (IPJ) PW/PD/PC/PJ, pengganti {@code PerformaPw/Pd/Pc/PjController} lama.
 * <ul>
 *     <li>Izin {@code indexperforma{pw|pd|pc|pj}.read|create|update|delete} (superadmin bebas).</li>
 *     <li>Cakupan: dibatasi pada tingkat yang lebih sempit antara tingkat survei dan tingkat user, mis. admin PC
 *     melihat semua survei PJ di cabangnya tetapi hanya survei PD/PW induknya sendiri.</li>
 *     <li>Poin {@code total_point} & {@code point_c1..c6} dihitung di server dari jawaban.</li>
 *     <li>Periode dibulatkan ke awal/akhir bulan dan tidak boleh bentrok dengan survei lain untuk unit yang sama.</li>
 *     <li>Hapus = soft delete ({@code deleted_at}, {@code deleted}, {@code deleted_by}). Unggah foto belum didukung (foto baru = {@code default.png}).</li>
 * </ul>
 */
@Log4j2
@Service
@Transactional
@RequiredArgsConstructor
public class PerformaService {

    static final String KOSONG = "\u0000";
    static final int MAKS_JAWABAN = 150;
    static final String FOTO_BAWAAN = "default.png";
    private static final List<String> LABEL_WILAYAH = List.of("Provinsi", "Kota/kabupaten", "Kecamatan", "Desa");

    /** Unit yang disurvei beserta kode induknya. */
    record Unit(String pw, String pd, String pc, String pj, String namaPj) {
    }

    record Periode(LocalDate mulai, LocalDate akhir) {
    }

    private final JdbcTemplate jdbc;
    private final CakupanAnggota cakupanAnggota;
    private final SoalPerforma soal;

    // ------------------------------------------------------------------ baca

    @Transactional(readOnly = true)
    public SoalDto kuesioner(Jwt jwt, TingkatPerforma t) {
        Akses.wajib(jwt, t.izin("read"));
        Map<String, Integer> maks = soal.maksimal();
        List<SoalDto.Kategori> kategori = soal.kategori().stream().map(k -> new SoalDto.Kategori(k.kode(), k.nama(),
                maks.getOrDefault(k.kode(), 0),
                soal.soal().stream().filter(s -> s.kategori().equals(k.kode()))
                        .map(s -> new SoalDto.Soal(s.kode(), s.teks().get(t.kode), s.pilihan(), SoalPerforma.SYARAT.get(s.kode())))
                        .toList())).toList();
        int total = maks.values().stream().mapToInt(Integer::intValue).sum();
        return new SoalDto(t.kode, total, kategori, SoalPerforma.ISIAN);
    }

    @Transactional(readOnly = true)
    public List<PerformaDto> daftar(Jwt jwt, TingkatPerforma t) {
        Akses.wajib(jwt, t.izin("read"));
        List<Object> isi = new ArrayList<>();
        String w = cakupanSql(t, cakupanAnggota.dari(jwt), isi);
        return jdbc.queryForList(sqlPilih(t) + " where p.deleted_at is null" + w
                        + " order by p.start_periode desc, p.kd desc", isi.toArray())
                .stream().map(r -> dto(t, r)).toList();
    }

    @Transactional(readOnly = true)
    public PerformaDto detail(Jwt jwt, TingkatPerforma t, long id) {
        Akses.wajib(jwt, t.izin("read"));
        return dto(t, baris(t, cakupanAnggota.dari(jwt), id));
    }

    // ------------------------------------------------------------------ tulis

    public PerformaDto tambah(Jwt jwt, TingkatPerforma t, PerformaRequest req) {
        Akses.wajib(jwt, t.izin("create"));
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        Map<String, Object> kolom = siapkan(t, c, req, null, Map.of(), jwt);
        Timestamp now = (Timestamp) kolom.get("updated_at");
        kolom.put("created_at", now);
        kolom.put("created_by", jwt.getSubject());
        kolom.put("foto", FOTO_BAWAAN);

        List<Object> isi = new ArrayList<>(kolom.values());
        String sql = "insert into " + t.tabel() + " (" + String.join(", ", kolom.keySet()) + ") values ("
                + kolom.keySet().stream().map(k -> "?").collect(Collectors.joining(", ")) + ")";
        KeyHolder key = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < isi.size(); i++) {
                ps.setObject(i + 1, isi.get(i));
            }
            return ps;
        }, key);
        long id = Objects.requireNonNull(key.getKey(), "id baru").longValue();
        log.info("IPJ {} {} ditambahkan oleh {}", t.kode, id, jwt.getSubject());
        return dto(t, baris(t, c, id));
    }

    public PerformaDto ubah(Jwt jwt, TingkatPerforma t, long id, PerformaRequest req) {
        Akses.wajib(jwt, t.izin("update"));
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        Map<String, Object> lama = baris(t, c, id);
        Map<String, Object> kolom = siapkan(t, c, req, id, jawabanDari(lama), jwt);

        List<Object> isi = new ArrayList<>(kolom.values());
        isi.add(id);
        jdbc.update("update " + t.tabel() + " set "
                + kolom.keySet().stream().map(k -> k + " = ?").collect(Collectors.joining(", "))
                + " where kd = ? and deleted_at is null", isi.toArray());
        log.info("IPJ {} {} diubah oleh {}", t.kode, id, jwt.getSubject());
        return dto(t, baris(t, c, id));
    }

    public void hapus(Jwt jwt, TingkatPerforma t, long id) {
        Akses.wajib(jwt, t.izin("delete"));
        baris(t, cakupanAnggota.dari(jwt), id);
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        jdbc.update("update " + t.tabel() + " set deleted_at = ?, deleted = 1, deleted_by = ? where kd = ? and deleted_at is null",
                now, jwt.getSubject(), id);
        log.info("IPJ {} {} dihapus oleh {}", t.kode, id, jwt.getSubject());
    }

    /** Validasi permintaan lalu susun nilai kolom (tanpa kolom created_* & foto). */
    private Map<String, Object> siapkan(TingkatPerforma t, CakupanWilayah c, PerformaRequest req, Long id,
                                        Map<String, String> jawabanLama, Jwt jwt) {
        Unit u = unit(t, req);
        if (!mencakup(t, c, u)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "DI_LUAR_CAKUPAN",
                    "Afwan, unit ini di luar cakupan wilayah ukhti.");
        }
        List<String> wilayah = wilayah(t, req);
        Periode p = periode(req.periodeMulai(), req.periodeAkhir());
        cekBentrok(t, u, p, id);
        Map<String, String> jawaban = jawaban(req.jawaban(), jawabanLama);
        Map<String, Integer> poin = soal.hitung(jawaban);

        Map<String, Object> k = new LinkedHashMap<>();
        k.put("kd_pw", u.pw());
        if (t.punyaPd()) {
            k.put("kd_pd", u.pd());
        }
        if (t.punyaPc()) {
            k.put("kd_pc", u.pc());
        }
        if (t == TingkatPerforma.PJ) {
            k.put("kd_pj", u.pj());
            k.put("nama_pj", u.namaPj());
        }
        k.put(t.kolomKetua, req.ketua().trim());
        k.put("no_hp", kosongJadiNull(req.noHp()));
        k.put("alamat", kosongJadiNull(req.alamat()));
        for (int i = 0; i < t.kolomWilayah.size(); i++) {
            k.put(t.kolomWilayah.get(i), wilayah.get(i));
        }
        k.putAll(jawaban);
        k.put("start_periode", java.sql.Date.valueOf(p.mulai()));
        k.put("end_periode", java.sql.Date.valueOf(p.akhir()));
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        k.put("last_survey", now);
        k.put("updated_at", now);
        k.put("updated_by", jwt.getSubject());
        k.put("total_point", poin.values().stream().mapToInt(Integer::intValue).sum());
        poin.forEach((kat, v) -> k.put("point_" + kat, v));
        return k;
    }

    // ------------------------------------------------------------------ hitung ulang

    /** Hasil hitung ulang poin satu tingkat. */
    public record HasilHitungUlang(String tingkat, int diperiksa, int diperbarui) {
    }

    /**
     * Hitung ulang total_point & point_* semua survei satu tingkat dari jawaban tersimpan, mis. setelah tabel poin
     * diubah (port performa:hitung-poin / PoinPerforma::hitungUlangSemua). Hanya baris yang poinnya berubah yang ditulis.
     */
    @Transactional
    public HasilHitungUlang hitungUlang(Jwt jwt, TingkatPerforma t) {
        Akses.wajib(jwt, "performa.hitung_ulang");
        List<String> kolomPoin = new ArrayList<>(List.of("total_point"));
        soal.kategori().forEach(k -> kolomPoin.add("point_" + k.kode()));
        String sql = "select kd, " + String.join(", ", kolomPoin) + ", " + String.join(", ", soal.kolomJawaban())
                + " from " + t.tabel() + " order by kd";
        List<Map<String, Object>> baris = jdbc.queryForList(sql);
        String ubah = "update " + t.tabel() + " set " + kolomPoin.stream().map(k -> k + " = ?").collect(Collectors.joining(", "))
                + " where kd = ?";
        int diperbarui = 0;
        for (Map<String, Object> r : baris) {
            Map<String, Integer> poin = soal.hitung(jawabanDari(r));
            List<Object> baru = new ArrayList<>();
            baru.add(poin.values().stream().mapToInt(Integer::intValue).sum());
            soal.kategori().forEach(k -> baru.add(poin.getOrDefault(k.kode(), 0)));
            List<Object> lama = kolomPoin.stream().map(k -> (Object) angka(r.get(k))).toList();
            if (!lama.equals(baru)) {
                List<Object> arg = new ArrayList<>(baru);
                arg.add(r.get("kd"));
                jdbc.update(ubah, arg.toArray());
                diperbarui++;
            }
        }
        log.info("Hitung ulang poin performa {}: {} diperiksa, {} diperbarui oleh {}", t.kode, baris.size(), diperbarui, jwt.getSubject());
        return new HasilHitungUlang(t.kode, baris.size(), diperbarui);
    }

    // ------------------------------------------------------------------ validasi

    Unit unit(TingkatPerforma t, PerformaRequest req) {
        String kode = req.kode().trim();
        return switch (t) {
            case PW -> {
                if (jdbc.queryForList("select kd_pw from t_pw where kd_pw = ?", String.class, kode).isEmpty()) {
                    throw salah("PW_TIDAK_ADA", "PW " + kode + " tidak ditemukan.");
                }
                yield new Unit(kode, null, null, null, null);
            }
            case PD -> {
                List<String> pw = jdbc.queryForList("select kd_pw from t_pd where kd_pd = ?", String.class, kode);
                if (pw.isEmpty()) {
                    throw salah("PD_TIDAK_ADA", "PD " + kode + " tidak ditemukan.");
                }
                yield new Unit(pw.getFirst(), kode, null, null, null);
            }
            case PC -> {
                Map<String, Object> induk = indukPc(kode);
                yield new Unit((String) induk.get("kd_pw"), (String) induk.get("kd_pd"), kode, null, null);
            }
            case PJ -> {
                String namaPj = SoalPerforma.bersih(req.namaPj());
                String pc = SoalPerforma.bersih(req.pc());
                if (namaPj.isEmpty()) {
                    throw salah("NAMA_PJ_WAJIB", "Nama PJ wajib diisi.");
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

    /** Kode wilayah administratif berjenjang sesuai tingkat; tiap kode harus anak dari kode sebelumnya. */
    List<String> wilayah(TingkatPerforma t, PerformaRequest req) {
        List<String> nilai = new ArrayList<>();
        List<String> masuk = new ArrayList<>(List.of(SoalPerforma.bersih(req.provinsi()), SoalPerforma.bersih(req.kota()),
                SoalPerforma.bersih(req.kecamatan()), SoalPerforma.bersih(req.desa())));
        for (int i = 0; i < t.kolomWilayah.size(); i++) {
            String v = masuk.get(i);
            if (v.isEmpty()) {
                throw salah("WILAYAH_WAJIB", LABEL_WILAYAH.get(i) + " wajib diisi.");
            }
            int n = switch (i) {
                case 0 -> hitung("select count(*) from t_provinsi where id = ?", v);
                case 1 -> hitung("select count(*) from t_kabupaten where id = ? and provinsi_id = ?", v, nilai.get(0));
                case 2 -> hitung("select count(*) from t_kecamatan where id = ? and kabupaten_id = ?", v, nilai.get(1));
                default -> hitung("select count(*) from t_desa where id = ? and kecamatan_id = ?", v, nilai.get(2));
            };
            if (n == 0) {
                throw salah("WILAYAH_TIDAK_VALID", LABEL_WILAYAH.get(i) + " tidak valid.");
            }
            nilai.add(v);
        }
        return nilai;
    }

    static Periode periode(String mulai, String akhir) {
        YearMonth m = bulan(mulai, "Periode mulai");
        YearMonth a = bulan(akhir, "Periode berakhir");
        if (a.isBefore(m)) {
            throw salah("PERIODE_TIDAK_VALID", "Periode berakhir harus setelah periode mulai.");
        }
        return new Periode(m.atDay(1), a.atEndOfMonth());
    }

    private static YearMonth bulan(String s, String label) {
        String v = SoalPerforma.bersih(s);
        try {
            return v.length() == 7 ? YearMonth.parse(v) : YearMonth.from(LocalDate.parse(v));
        } catch (DateTimeParseException e) {
            throw salah("PERIODE_TIDAK_VALID", label + " tidak valid. Silakan pilih ulang.");
        }
    }

    private void cekBentrok(TingkatPerforma t, Unit u, Periode p, Long id) {
        List<Object> isi = new ArrayList<>();
        StringBuilder sql = new StringBuilder("select count(*) from " + t.tabel() + " where deleted_at is null and ");
        sql.append(t.kolomUnit).append(" = ?");
        isi.add(switch (t) {
            case PW -> u.pw();
            case PD -> u.pd();
            case PC -> u.pc();
            case PJ -> u.pj();
        });
        if (t == TingkatPerforma.PJ) {
            sql.append(" and kd_pc = ?");
            isi.add(u.pc());
        }
        if (id != null) {
            sql.append(" and kd <> ?");
            isi.add(id);
        }
        sql.append(" and start_periode <= ? and end_periode >= ?");
        isi.add(java.sql.Date.valueOf(p.akhir()));
        isi.add(java.sql.Date.valueOf(p.mulai()));
        if (hitung(sql.toString(), isi.toArray()) > 0) {
            throw salah("PERIODE_BENTROK", "Survei untuk " + t.name() + " ini pada periode yang sama sudah ada. "
                    + "Silakan pilih periode yang berbeda.");
        }
    }

    /**
     * Bersihkan jawaban: soal yang ditanyakan wajib dijawab dengan salah satu pilihan (atau nilai lama yang
     * tersimpan, agar data lama tetap bisa disunting); soal bersyarat yang tidak ditanyakan & isian yang tidak
     * tampil disimpan null. Hasilnya berisi semua kolom jawaban.
     */
    Map<String, String> jawaban(Map<String, String> masuk, Map<String, String> lama) {
        Map<String, String> bersih = new LinkedHashMap<>();
        soal.kolomJawaban().forEach(k -> bersih.put(k, SoalPerforma.bersih(masuk.get(k))));

        Map<String, String> hasil = new LinkedHashMap<>();
        List<String> kosong = new ArrayList<>();
        List<String> salah = new ArrayList<>();
        for (Soal s : soal.soal()) {
            String j = bersih.get(s.kode());
            if (!soal.ditanyakan(s.kode(), bersih)) {
                hasil.put(s.kode(), null);
            } else if (j.isEmpty()) {
                kosong.add(s.kode());
            } else {
                Pilihan p = soal.cocok(s.kode(), j);
                if (p != null) {
                    hasil.put(s.kode(), p.label());
                } else if (j.equals(SoalPerforma.bersih(lama.get(s.kode())))) {
                    hasil.put(s.kode(), j);
                } else {
                    salah.add(s.kode());
                }
            }
        }
        for (Isian i : SoalPerforma.ISIAN) {
            String j = bersih.get(i.kode());
            if (!SoalPerforma.ditanyakan(i.syarat(), bersih) || j.isEmpty()) {
                hasil.put(i.kode(), null);
            } else if (j.length() > MAKS_JAWABAN) {
                salah.add(i.kode());
            } else {
                hasil.put(i.kode(), j);
            }
        }
        if (!kosong.isEmpty()) {
            throw salah("JAWABAN_BELUM_LENGKAP", "Jawaban belum lengkap: " + String.join(", ", kosong) + ".");
        }
        if (!salah.isEmpty()) {
            throw salah("JAWABAN_TIDAK_SESUAI", "Jawaban tidak sesuai pilihan: " + String.join(", ", salah) + ".");
        }
        return hasil;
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

    static boolean mencakup(TingkatPerforma t, CakupanWilayah c, Unit u) {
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

    /** Filter tabel performa (alias {@code p}); kode kosong di cakupan tidak mencocokkan apa pun. */
    static String cakupanSql(TingkatPerforma t, CakupanWilayah c, List<Object> isi) {
        int level = levelUser(c);
        if (level == 0) {
            return "";
        }
        return switch (Math.min(level, t.level)) {
            case 1 -> {
                isi.add(kode(c.getPw()));
                yield " and p.kd_pw = ?";
            }
            case 2 -> {
                isi.add(kode(c.getPd()));
                yield " and p.kd_pd = ?";
            }
            case 3 -> {
                isi.add(kode(c.getPc()));
                yield " and p.kd_pc = ?";
            }
            default -> {
                isi.add(kode(c.getPc()));
                isi.add(kode(c.getPj()));
                yield " and p.kd_pc = ? and p.kd_pj = ?";
            }
        };
    }

    // ------------------------------------------------------------------ bantuan SQL

    static String sqlPilih(TingkatPerforma t) {
        StringBuilder s = new StringBuilder("select p.*, w.nama_pw n_pw");
        StringBuilder j = new StringBuilder(" from " + t.tabel() + " p left join t_pw w on w.kd_pw = p.kd_pw");
        if (t.punyaPd()) {
            s.append(", d.nama_pd n_pd");
            j.append(" left join t_pd d on d.kd_pd = p.kd_pd");
        }
        if (t.punyaPc()) {
            s.append(", c.nama_pc n_pc");
            j.append(" left join t_pc c on c.kd_pc = p.kd_pc");
        }
        s.append(", pr.nama n_provinsi");
        j.append(" left join t_provinsi pr on pr.id = p.provinsi");
        if (t.kolomWilayah.contains("kota")) {
            s.append(", kb.nama n_kota");
            j.append(" left join t_kabupaten kb on kb.id = p.kota");
        }
        if (t.kolomWilayah.contains("kecamatan")) {
            s.append(", kc.nama n_kecamatan");
            j.append(" left join t_kecamatan kc on kc.id = p.kecamatan");
        }
        if (t.kolomWilayah.contains("desa")) {
            s.append(", ds.nama n_desa");
            j.append(" left join t_desa ds on ds.id = p.desa");
        }
        return s.append(j).toString();
    }

    /**
     * Kunci S3 foto survei seperti Laravel: images/performa/{tingkat}/{nama PW}[/{nama PD}[/{nama PC}[/{nama PJ}]]]/{foto};
     * {@code null} bila foto kosong / bawaan. Izin & cakupan sama dengan detail.
     */
    @Transactional(readOnly = true)
    public String kunciFoto(Jwt jwt, TingkatPerforma t, long id) {
        Akses.wajib(jwt, t.izin("read"));
        return kunciFoto(t, baris(t, cakupanAnggota.dari(jwt), id));
    }

    /** Tujuan unggah foto: izin update & cakupan wilayah sama seperti ubah data; nama berkas berawalan kode unit (Laravel). */
    @Transactional(readOnly = true)
    public TujuanFoto tujuanFoto(Jwt jwt, TingkatPerforma t, long id) {
        Akses.wajib(jwt, t.izin("update"));
        Map<String, Object> r = baris(t, cakupanAnggota.dari(jwt), id);
        return new TujuanFoto(folderFoto(t, r), teks(r.get(t.kolomUnit)), kunciFoto(t, r));
    }

    /** Simpan nama berkas foto baru di kolom foto. */
    @Transactional
    public void simpanFoto(Jwt jwt, TingkatPerforma t, long id, String foto) {
        jdbc.update("update " + t.tabel() + " set foto = ?, updated_at = ?, updated_by = ? where kd = ? and deleted_at is null",
                foto, Timestamp.valueOf(LocalDateTime.now()), jwt.getSubject(), id);
        log.info("Foto IPJ {} {} diganti oleh {}", t.kode, id, jwt.getSubject());
    }

    static String kunciFoto(TingkatPerforma t, Map<String, Object> r) {
        String foto = teks(r.get("foto"));
        if (foto == null || foto.isBlank() || FOTO_BAWAAN.equals(foto) || foto.contains("/") || foto.contains("..")) {
            return null;
        }
        return folderFoto(t, r) + foto;
    }

    /** images/performa/{t}/{PW}[/{PD}[/{PC}[/{PJ}]]]/ seperti Laravel. */
    static String folderFoto(TingkatPerforma t, Map<String, Object> r) {
        List<String> bagian = new ArrayList<>(List.of("images/performa/" + t.kode, String.valueOf(teks(r.get("n_pw")))));
        if (t.punyaPd()) {
            bagian.add(String.valueOf(teks(r.get("n_pd"))));
        }
        if (t.punyaPc()) {
            bagian.add(String.valueOf(teks(r.get("n_pc"))));
        }
        if (t == TingkatPerforma.PJ) {
            bagian.add(String.valueOf(teks(r.get("nama_pj"))));
        }
        return String.join("/", bagian) + "/";
    }

    private Map<String, Object> baris(TingkatPerforma t, CakupanWilayah c, long id) {
        List<Object> isi = new ArrayList<>();
        String w = cakupanSql(t, c, isi);
        isi.add(id);
        List<Map<String, Object>> r = jdbc.queryForList(sqlPilih(t) + " where p.deleted_at is null" + w + " and p.kd = ?",
                isi.toArray());
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "PERFORMA_TIDAK_ADA",
                    "Data index performa tidak ditemukan atau di luar cakupan wilayah ukhti.");
        }
        return r.getFirst();
    }

    private Map<String, String> jawabanDari(Map<String, Object> r) {
        Map<String, String> j = new LinkedHashMap<>();
        soal.kolomJawaban().forEach(k -> j.put(k, teks(r.get(k))));
        return j;
    }

    PerformaDto dto(TingkatPerforma t, Map<String, Object> r) {
        Map<String, Integer> poin = new LinkedHashMap<>();
        soal.kategori().forEach(k -> poin.put(k.kode(), angka(r.get("point_" + k.kode()))));
        String nama = switch (t) {
            case PW -> teks(r.get("n_pw"));
            case PD -> teks(r.get("n_pd"));
            case PC -> teks(r.get("n_pc"));
            case PJ -> teks(r.get("nama_pj"));
        };
        return new PerformaDto(
                ((Number) r.get("kd")).longValue(), t.kode, teks(r.get(t.kolomUnit)), nama,
                teks(r.get("kd_pw")), teks(r.get("n_pw")),
                teks(r.get("kd_pd")), teks(r.get("n_pd")),
                teks(r.get("kd_pc")), teks(r.get("n_pc")),
                teks(r.get(t.kolomKetua)), teks(r.get("no_hp")), teks(r.get("alamat")),
                teks(r.get("provinsi")), teks(r.get("n_provinsi")),
                teks(r.get("kota")), teks(r.get("n_kota")),
                teks(r.get("kecamatan")), teks(r.get("n_kecamatan")),
                teks(r.get("desa")), teks(r.get("n_desa")),
                tanggal(r.get("start_periode")), tanggal(r.get("end_periode")), tanggal(r.get("last_survey")),
                angka(r.get("total_point")), poin, jawabanDari(r), teks(r.get("foto")));
    }

    static String tanggal(Object v) {
        return switch (v) {
            case null -> null;
            case java.sql.Date d -> d.toLocalDate().toString();
            case Timestamp ts -> ts.toLocalDateTime().withNano(0).toString();
            case LocalDateTime dt -> dt.withNano(0).toString();
            default -> v.toString();
        };
    }

    private static Integer angka(Object v) {
        return v instanceof Number n ? n.intValue() : null;
    }

    private static String teks(Object v) {
        return v == null ? null : v.toString();
    }

    private int hitung(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    private static String kosongJadiNull(String s) {
        String v = SoalPerforma.bersih(s);
        return v.isEmpty() ? null : v;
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

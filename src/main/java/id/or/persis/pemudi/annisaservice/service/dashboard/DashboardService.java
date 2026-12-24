package id.or.persis.pemudi.annisaservice.service.dashboard;

import id.or.persis.pemudi.annisaservice.dto.dashboard.DashboardDto;
import id.or.persis.pemudi.annisaservice.dto.dashboard.DashboardDto.HeregistrasiPc;
import id.or.persis.pemudi.annisaservice.dto.dashboard.DashboardDto.Item;
import id.or.persis.pemudi.annisaservice.dto.dashboard.DashboardDto.Pengaderan;
import id.or.persis.pemudi.annisaservice.dto.dashboard.DashboardDto.Ringkasan;
import id.or.persis.pemudi.annisaservice.dto.dashboard.DashboardDto.Struktur;
import id.or.persis.pemudi.annisaservice.dto.dashboard.DashboardDto.Tahunan;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.service.auth.CakupanResolver;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.10
 */
/**
 * Ringkasan dashboard (pengganti DashboardController Laravel). Semua angka dibatasi cakupan wilayah role
 * yang login: PP semua data, PW/PD/PC wilayahnya, PJ dan anggota biasa jamaahnya sendiri (hanya agregat).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    static final String IZIN = "dashboard.read";
    static final int TAHUN_AWAL = 2022;
    static final String KOSONG = "\u0000";
    static final ZoneId ZONA = ZoneId.of("Asia/Jakarta");

    /** Anggota aktif yang sudah tercatat di PW, PD dan PC (sama dengan kartu "Anggota" di dashboard lama). */
    static final String AKTIF = " a.deleted_at is null and a.status_aktif = 'ACTIVE'"
            + " and a.pw is not null and a.pd is not null and a.pc is not null";

    static final List<String> URUTAN_USIA = List.of("0–19", "20–25", "26–30", "31–35", "36–40", "> 40");
    static final List<String> URUTAN_MARITAL = List.of("Single", "Menikah", "Janda", "Duda");
    static final List<String> URUTAN_DARAH = List.of("A", "B", "AB", "O", "Tidak tahu");
    static final List<String> URUTAN_JENIS = List.of("Biasa", "Tersiar", "Kehormatan");
    static final List<String> URUTAN_STATUS = List.of("Aktif", "Non aktif", "Tidak heregistrasi", "Mutasi",
            "Meninggal", "Mengundurkan diri");

    /** Cakupan wilayah dashboard; kode {@code null} diganti {@link #KOSONG} agar tidak mencocokkan apa pun. */
    record Lingkup(String tingkat, String pw, String pd, String pc, String pj) {
    }

    private final JdbcTemplate jdbc;
    private final AnggotaRepository anggotaRepository;

    public DashboardDto ringkasan(Jwt jwt) {
        Akses.wajib(jwt, IZIN);
        Lingkup l = lingkup(jwt);
        int tahunIni = LocalDate.now(ZONA).getYear();

        List<Object> isi = new ArrayList<>();
        String cakupan = cakupanAnggotaSql(l, isi);
        Object[] p = isi.toArray();
        String aktif = " from t_anggota a where" + AKTIF + cakupan;

        long anggotaAktif = hitung("select count(*)" + aktif, p);
        long sudahHer = hitung("select count(*)" + aktif + " and a.status_her = 'SUDAH_BAYAR'", p);
        long userTeregistrasi = hitung("select count(distinct a.npa) from t_anggota a join t_login u on u.npa = a.npa where"
                + AKTIF + cakupan, p);

        List<Tahunan> baruPerTahun = anggotaBaruPerTahun(cakupan, p, tahunIni);
        long baruIni = baruPerTahun.getLast().baru();
        long baruLalu = baruPerTahun.size() > 1 ? baruPerTahun.get(baruPerTahun.size() - 2).baru() : 0;

        Map<String, List<Item>> statistik = new LinkedHashMap<>();
        statistik.put("usia", kelompok("timestampdiff(year, a.tanggal_lahir, curdate())", "", cakupan, p,
                DashboardService::rentangUsia, URUTAN_USIA, "Belum diisi"));
        statistik.put("pendidikan", kelompok("m.pendidikan",
                " left join t_master_pendidikan m on m.id_tingkat_pendidikan = a.pendidikan_terakhir", cakupan, p,
                DashboardService::labelPendidikan, urutanPendidikan(), "Belum diisi"));
        statistik.put("marital", kelompok("a.status_merital", "", cakupan, p,
                DashboardService::labelMarital, URUTAN_MARITAL, "Belum diisi"));
        statistik.put("darah", kelompok("a.gol_darah", "", cakupan, p,
                DashboardService::labelDarah, URUTAN_DARAH, "Belum diisi"));
        statistik.put("jenis", kelompok("a.jenis_keanggotaan", "", cakupan, p,
                DashboardService::labelJenis, URUTAN_JENIS, "Belum diisi"));
        statistik.put("status", statusKeanggotaan(cakupan, p));
        statistik.put("orangtua", statusOrangTua(cakupan, p));

        return new DashboardDto(l.tingkat(),
                new Ringkasan(anggotaAktif, sudahHer, userTeregistrasi, tahunIni, baruIni, baruLalu),
                pengaderan(cakupan, p),
                struktur(l),
                baruPerTahun,
                pertumbuhanAnggotaAktif(cakupan, p, tahunIni),
                heregistrasiPerPc(cakupan, p),
                statistik);
    }

    Lingkup lingkup(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        String tingkat = CakupanResolver.tingkat(roles == null ? List.of() : roles);
        if (CakupanResolver.PP.equals(tingkat)) {
            return new Lingkup(tingkat, null, null, null, null);
        }
        Anggota a = anggotaRepository.findByNpaAndDeletedAtIsNull(jwt.getSubject()).orElse(null);
        if (a == null) {
            return new Lingkup(tingkat, KOSONG, KOSONG, KOSONG, KOSONG);
        }
        return new Lingkup(tingkat,
                kode(a.getPw() != null ? a.getPw().getKdPw() : null),
                kode(a.getPd() != null ? a.getPd().getKdPd() : null),
                kode(a.getPc() != null ? a.getPc().getKdPc() : null),
                kode(a.getPj()));
    }

    /** Filter t_anggota (alias {@code a}); PJ dan anggota biasa melihat jamaahnya sendiri seperti dashboard lama. */
    static String cakupanAnggotaSql(Lingkup l, List<Object> isi) {
        return switch (l.tingkat()) {
            case CakupanResolver.PP -> "";
            case CakupanResolver.PW -> {
                isi.add(kode(l.pw()));
                yield " and a.pw = ?";
            }
            case CakupanResolver.PD -> {
                isi.add(kode(l.pd()));
                yield " and a.pd = ?";
            }
            case CakupanResolver.PC -> {
                isi.add(kode(l.pc()));
                yield " and a.pc = ?";
            }
            default -> {
                isi.add(kode(l.pc()));
                isi.add(kode(l.pj()));
                yield " and a.pc = ? and a.pj = ?";
            }
        };
    }

    /**
     * Filter tabel monografi/performa tingkat {@code tabel}: dibatasi pada tingkat yang lebih sempit antara
     * tingkat tabel dan cakupan user, mis. admin PC melihat semua PJ di cabangnya tetapi hanya PD-nya sendiri.
     */
    static String cakupanStrukturSql(String tabel, String kolomPj, Lingkup l, List<Object> isi) {
        int cakupan = switch (l.tingkat()) {
            case CakupanResolver.PP -> 0;
            case CakupanResolver.PW -> 1;
            case CakupanResolver.PD -> 2;
            case CakupanResolver.PC -> 3;
            default -> 4;
        };
        if (cakupan == 0) {
            return "";
        }
        int tingkatTabel = List.of("PW", "PD", "PC", "PJ").indexOf(tabel) + 1;
        return switch (Math.min(cakupan, tingkatTabel)) {
            case 1 -> {
                isi.add(kode(l.pw()));
                yield " and kd_pw = ?";
            }
            case 2 -> {
                isi.add(kode(l.pd()));
                yield " and kd_pd = ?";
            }
            case 3 -> {
                isi.add(kode(l.pc()));
                yield " and kd_pc = ?";
            }
            default -> {
                isi.add(kode(l.pj()));
                yield " and " + kolomPj + " = ?";
            }
        };
    }

    private List<Struktur> struktur(Lingkup l) {
        List<Struktur> hasil = new ArrayList<>();
        for (String t : List.of("PW", "PD", "PC", "PJ")) {
            String s = t.toLowerCase(Locale.ROOT);
            List<Object> im = new ArrayList<>();
            String wm = cakupanStrukturSql(t, "kode_pj", l, im);
            List<Object> ip = new ArrayList<>();
            String wp = cakupanStrukturSql(t, "kd_pj", l, ip);
            hasil.add(new Struktur(t,
                    hitung("select count(*) from t_monografi_" + s + " where deleted_at is null" + wm, im.toArray()),
                    hitung("select count(*) from t_performa_" + s + " where deleted_at is null" + wp, ip.toArray())));
        }
        return hasil;
    }

    /**
     * Level dari t_anggota.level_tafiq (0 Pra Ma'ruf, 1 Ma'ruf, 2 PKP, 3 TAM) untuk anggota aktif yang sudah
     * heregistrasi. Level 0 juga nilai bawaan, jadi Pra Ma'ruf hanya yang punya riwayat PRAMARUF.
     */
    private Pengaderan pengaderan(String cakupan, Object[] p) {
        String pramaruf = "exists (select 1 from t_anggota_tafiq t where t.id_anggota = a.id_anggota"
                + " and t.level_tafiq = 'PRAMARUF' and t.deleted_at is null)";
        return jdbc.queryForObject("select"
                        + " coalesce(sum(case when a.level_tafiq = 0 and " + pramaruf + " then 1 else 0 end), 0) pra,"
                        + " coalesce(sum(case when a.level_tafiq = 0 and not " + pramaruf + " then 1 else 0 end), 0) kosong,"
                        + " coalesce(sum(case when a.level_tafiq = 1 then 1 else 0 end), 0) maruf,"
                        + " coalesce(sum(case when a.level_tafiq = 2 then 1 else 0 end), 0) pkp,"
                        + " coalesce(sum(case when a.level_tafiq = 3 then 1 else 0 end), 0) tam"
                        + " from t_anggota a where" + AKTIF + " and a.status_her = 'SUDAH_BAYAR'" + cakupan,
                (rs, i) -> new Pengaderan(rs.getLong("pra"), rs.getLong("maruf"), rs.getLong("pkp"),
                        rs.getLong("tam"), rs.getLong("kosong")), p);
    }

    /** Anggota baru per tahun dari prefix NPA (22.xxxx = 2022), apa pun statusnya sekarang. */
    private List<Tahunan> anggotaBaruPerTahun(String cakupan, Object[] p, int tahunIni) {
        Map<Integer, Long> perTahun = new LinkedHashMap<>();
        jdbc.query("select substring(a.npa, 1, 2) th, count(*) n from t_anggota a where a.deleted_at is null"
                + cakupan + " group by th", rs -> {
            Integer th = tahunNpa(rs.getString("th"));
            if (th != null) {
                perTahun.merge(th, rs.getLong("n"), Long::sum);
            }
        }, p);
        List<Tahunan> hasil = new ArrayList<>();
        for (int t = TAHUN_AWAL; t <= Math.max(TAHUN_AWAL, tahunIni); t++) {
            hasil.add(new Tahunan(String.valueOf(t), perTahun.getOrDefault(t, 0L), null));
        }
        return hasil;
    }

    /** Anggota aktif per tahun daftar (reg_date, atau created_date bila kosong) dan totalnya secara kumulatif. */
    private List<Tahunan> pertumbuhanAnggotaAktif(String cakupan, Object[] p, int tahunIni) {
        Map<Integer, Long> perTahun = new LinkedHashMap<>();
        jdbc.query("select year(coalesce(a.reg_date, a.created_date)) th, count(*) n from t_anggota a where"
                + AKTIF + cakupan + " group by th", rs -> {
            int th = rs.getInt("th");
            perTahun.put(rs.wasNull() ? null : th, rs.getLong("n"));
        }, p);
        return kumulatif(perTahun, tahunIni);
    }

    static List<Tahunan> kumulatif(Map<Integer, Long> perTahun, int tahunIni) {
        long total = perTahun.entrySet().stream()
                .filter(e -> e.getKey() == null || e.getKey() < TAHUN_AWAL)
                .mapToLong(Map.Entry::getValue).sum();
        List<Tahunan> hasil = new ArrayList<>();
        for (int t = TAHUN_AWAL; t <= Math.max(TAHUN_AWAL, tahunIni); t++) {
            long baru = perTahun.getOrDefault(t, 0L);
            total += baru;
            hasil.add(new Tahunan(String.valueOf(t), baru, total));
        }
        return hasil;
    }

    /** Nama PD dan PW mengikuti hierarki master PC, bukan kolom pd/pw anggota yang bisa tidak konsisten. */
    private List<HeregistrasiPc> heregistrasiPerPc(String cakupan, Object[] p) {
        return jdbc.query("select a.pc kd_pc, c.nama_pc, d.nama_pd, w.nama_pw, count(*) jumlah,"
                        + " sum(case when a.status_her = 'SUDAH_BAYAR' then 1 else 0 end) sudah"
                        + " from t_anggota a left join t_pc c on c.kd_pc = a.pc"
                        + " left join t_pd d on d.kd_pd = c.kd_pd left join t_pw w on w.kd_pw = d.kd_pw"
                        + " where" + AKTIF + cakupan
                        + " group by a.pc, c.nama_pc, d.nama_pd, w.nama_pw order by w.nama_pw, d.nama_pd, c.nama_pc",
                (rs, i) -> new HeregistrasiPc(rs.getString("kd_pc"),
                        rs.getString("nama_pc") != null ? rs.getString("nama_pc") : rs.getString("kd_pc"),
                        rs.getString("nama_pd"), rs.getString("nama_pw"), rs.getLong("jumlah"), rs.getLong("sudah")), p);
    }

    /** Seluruh status anggota (bukan hanya yang aktif) yang sudah tercatat di PW, PD dan PC. */
    private List<Item> statusKeanggotaan(String cakupan, Object[] p) {
        Map<String, Long> mentah = new LinkedHashMap<>();
        jdbc.query("select a.status_aktif k, count(*) n from t_anggota a where a.deleted_at is null"
                        + " and a.pw is not null and a.pd is not null and a.pc is not null" + cakupan + " group by k",
                rs -> {
                    mentah.merge(String.valueOf(rs.getString("k")), rs.getLong("n"), Long::sum);
                }, p);
        return susun(mentah, DashboardService::labelStatus, URUTAN_STATUS, "Tanpa status");
    }

    /** Status keanggotaan orang tua (keluarga Ayah/Ibu) dari anggota aktif. */
    private List<Item> statusOrangTua(String cakupan, Object[] p) {
        String ortu = "select id_anggota,"
                + " max(case when hubungan = 'Ayah' and status_anggota = 'Anggota' then 1 else 0 end) ayah,"
                + " max(case when hubungan = 'Ibu' and status_anggota = 'Anggota' then 1 else 0 end) ibu,"
                + " max(case when hubungan = 'Ayah' and status_anggota = 'Bukan Anggota' then 1 else 0 end) ayah_bukan,"
                + " max(case when hubungan = 'Ibu' and status_anggota = 'Bukan Anggota' then 1 else 0 end) ibu_bukan"
                + " from t_anggota_keluarga where deleted_at is null and hubungan in ('Ayah', 'Ibu') group by id_anggota";
        return jdbc.queryForObject("select count(*) total,"
                + " coalesce(sum(case when o.ibu = 1 and o.ayah = 0 then 1 else 0 end), 0) hanya_ibu,"
                + " coalesce(sum(case when o.ayah = 1 and o.ibu = 0 then 1 else 0 end), 0) hanya_ayah,"
                + " coalesce(sum(case when o.ayah = 1 and o.ibu = 1 then 1 else 0 end), 0) keduanya,"
                + " coalesce(sum(case when o.ayah_bukan = 1 and o.ibu_bukan = 1 and o.ayah = 0 and o.ibu = 0"
                + " then 1 else 0 end), 0) keduanya_bukan,"
                + " coalesce(sum(case when o.id_anggota is null then 1 else 0 end), 0) belum_ada"
                + " from t_anggota a left join (" + ortu + ") o on o.id_anggota = a.id_anggota"
                + " where" + AKTIF + cakupan, (rs, i) -> {
            long hanyaIbu = rs.getLong("hanya_ibu");
            long hanyaAyah = rs.getLong("hanya_ayah");
            long keduanya = rs.getLong("keduanya");
            long keduanyaBukan = rs.getLong("keduanya_bukan");
            long belumAda = rs.getLong("belum_ada");
            long lainnya = rs.getLong("total") - belumAda - hanyaIbu - hanyaAyah - keduanya - keduanyaBukan;
            return List.of(new Item("Hanya ibu anggota", hanyaIbu, false),
                    new Item("Hanya ayah anggota", hanyaAyah, false),
                    new Item("Ayah & ibu anggota", keduanya, false),
                    new Item("Ayah & ibu bukan anggota", keduanyaBukan, false),
                    new Item("Lainnya", lainnya, false),
                    new Item("Belum ada data", belumAda, true));
        }, p);
    }

    private List<Item> kelompok(String ekspresi, String join, String cakupan, Object[] p,
                                Function<String, String> label, List<String> urutan, String labelKosong) {
        Map<String, Long> mentah = new LinkedHashMap<>();
        jdbc.query("select " + ekspresi + " k, count(*) n from t_anggota a" + join + " where" + AKTIF + cakupan
                + " group by k", rs -> {
            mentah.merge(String.valueOf(rs.getString("k")), rs.getLong("n"), Long::sum);
        }, p);
        return susun(mentah, label, urutan, labelKosong);
    }

    /** Petakan nilai mentah ke label; yang tidak dikenali dihitung sebagai {@code labelKosong} di urutan terakhir. */
    static List<Item> susun(Map<String, Long> mentah, Function<String, String> label, List<String> urutan,
                            String labelKosong) {
        Map<String, Long> jumlah = new LinkedHashMap<>();
        urutan.forEach(u -> jumlah.put(u, 0L));
        long kosong = 0;
        for (Map.Entry<String, Long> e : mentah.entrySet()) {
            String l = "null".equals(e.getKey()) ? null : label.apply(e.getKey());
            if (l == null) {
                kosong += e.getValue();
            } else {
                jumlah.merge(l, e.getValue(), Long::sum);
            }
        }
        List<Item> hasil = new ArrayList<>();
        jumlah.forEach((k, v) -> hasil.add(new Item(k, v, false)));
        if (kosong > 0) {
            hasil.add(new Item(labelKosong, kosong, true));
        }
        return hasil;
    }

    private List<String> urutanPendidikan() {
        return jdbc.queryForList("select pendidikan from t_master_pendidikan where deleted_at is null"
                        + " order by id_tingkat_pendidikan", String.class).stream()
                .map(DashboardService::labelPendidikan)
                .filter(s -> s != null)
                .distinct()
                .toList();
    }

    static String rentangUsia(String umur) {
        int u;
        try {
            u = Integer.parseInt(umur.trim());
        } catch (NumberFormatException e) {
            return null;
        }
        if (u < 0) {
            return null;
        }
        if (u < 20) {
            return "0–19";
        }
        if (u <= 25) {
            return "20–25";
        }
        if (u <= 30) {
            return "26–30";
        }
        if (u <= 35) {
            return "31–35";
        }
        return u <= 40 ? "36–40" : "> 40";
    }

    static String labelPendidikan(String v) {
        String s = v == null ? "" : v.trim();
        return s.isEmpty() || s.equalsIgnoreCase("KOSONG") || s.equals("-") ? null : s;
    }

    static String labelMarital(String v) {
        return switch (normal(v)) {
            case "SINGLE" -> "Single";
            case "MENIKAH" -> "Menikah";
            case "JANDA" -> "Janda";
            case "DUDA" -> "Duda";
            default -> null;
        };
    }

    /** Produksi juga menyimpan AB+, B+ atau nilai berspasi; rhesus diabaikan. */
    static String labelDarah(String v) {
        if (v != null && "-".equals(v.trim())) {
            return "Tidak tahu";
        }
        String s = normal(v).replace(" ", "").replace("+", "").replace("-", "");
        return URUTAN_DARAH.contains(s) ? s : null;
    }

    static String labelJenis(String v) {
        return switch (normal(v)) {
            case "BIASA" -> "Biasa";
            case "TERSIAR" -> "Tersiar";
            case "KEHORMATAN" -> "Kehormatan";
            default -> null;
        };
    }

    static String labelStatus(String v) {
        return switch (normal(v).replace('-', ' ')) {
            case "ACTIVE" -> "Aktif";
            case "NON ACTIVE" -> "Non aktif";
            case "TIDAK HEREGISTRASI", "TIDAK HER REGISTRASI" -> "Tidak heregistrasi";
            case "MUTASI", "MUTASI KE PERSISTRI" -> "Mutasi";
            case "MENINGGAL" -> "Meninggal";
            case "MENGUNDURKAN DIRI" -> "Mengundurkan diri";
            default -> null;
        };
    }

    /** "22" → 2022; prefix yang bukan dua digit diabaikan. */
    static Integer tahunNpa(String prefix) {
        if (prefix == null || !prefix.matches("\\d{2}")) {
            return null;
        }
        return 2000 + Integer.parseInt(prefix);
    }

    private long hitung(String sql, Object[] p) {
        Long n = jdbc.queryForObject(sql, Long.class, p);
        return n == null ? 0 : n;
    }

    private static String normal(String v) {
        return v == null ? "" : v.trim().toUpperCase(Locale.ROOT);
    }

    private static String kode(String v) {
        return v == null || v.isBlank() ? KOSONG : v;
    }
}

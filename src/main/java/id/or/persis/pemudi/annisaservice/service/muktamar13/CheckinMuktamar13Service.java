package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.AcaraMuktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static id.or.persis.pemudi.annisaservice.service.muktamar13.PanitiaMuktamar13Service.iso;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PanitiaMuktamar13Service.tanggal;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.salah;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.teks;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 10.54
 */

/** Acara Muktamar XIII & check-in kehadiran (port Muktamar13AcaraController, Muktamar13CheckinController & Muktamar13Kelompok). */
@Slf4j
@Service
@Transactional
public class CheckinMuktamar13Service {

    static final String ACARA = "t_muktamar13_acara";
    static final String KEHADIRAN = "t_muktamar13_kehadiran";
    private static final Pattern KODE = Pattern.compile("^[A-Z0-9]{8}$");
    private static final DateTimeFormatter LOKAL = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter SQL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Kelompok hadirin; morph = pendaftar_type aplikasi lama (dipakai bersama di t_muktamar13_kehadiran). */
    enum Kelompok {
        PESERTA("peserta", "Peserta", PesertaMuktamar13Service.PESERTA, "App\\Model\\Muktamar13Peserta", "status = 'peserta'"),
        PENINJAU("peninjau", "Peninjau", PesertaMuktamar13Service.PESERTA, "App\\Model\\Muktamar13Peserta", "status = 'peninjau'"),
        PENGGEMBIRA("penggembira", "Penggembira", PendaftaranMuktamar13Service.PENGGEMBIRA, "App\\Model\\Muktamar13Penggembira", null),
        UNDANGAN("undangan", "Undangan", PendaftaranMuktamar13Service.UNDANGAN, "App\\Model\\Muktamar13Undangan", null),
        PANITIA("panitia", "Panitia", PanitiaMuktamar13Service.PANITIA, "App\\Model\\Muktamar13Panitia", null),
        TASYKIL_LHK("tasykil_lhk", "Tasykil LHK", TasykilLhkMuktamar13Service.TASYKIL, "App\\Model\\Muktamar13TasykilLhk", null),
        PANITIA_SUARA("panitia_suara", "Panitia (hak suara)", PanitiaMuktamar13Service.PANITIA, "App\\Model\\Muktamar13Panitia", "hak_suara = 1");

        final String kunci;
        final String label;
        final String tabel;
        final String morph;
        final String syarat;

        Kelompok(String kunci, String label, String tabel, String morph, String syarat) {
            this.kunci = kunci;
            this.label = label;
            this.tabel = tabel;
            this.morph = morph;
            this.syarat = syarat;
        }

        static final List<Kelompok> UMUM = List.of(PESERTA, PENINJAU, PENGGEMBIRA, UNDANGAN, PANITIA, TASYKIL_LHK);
    }

    /** Satu pendaftar dari salah satu tabel kelompok. */
    record Pendaftar(Kelompok kelompok, Map<String, Object> data) {
        long id() {
            return ((Number) data.get("id")).longValue();
        }

        String npa() {
            Object n = data.get("npa");
            return n == null || n.toString().isBlank() ? null : n.toString();
        }

        boolean peserta() {
            return kelompok == Kelompok.PESERTA || kelompok == Kelompok.PENINJAU;
        }
    }

    record AcaraData(long id, String nama, String waktuMulai, String tempat, String komisi, boolean aktif, String dibuatOleh) {
    }

    private final JdbcTemplate jdbc;

    public CheckinMuktamar13Service(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------ acara

    @Transactional(readOnly = true)
    public AcaraMuktamar13Dto.HalamanAcara halamanAcara(Jwt jwt) {
        Akses.wajib(jwt, "muktamar13.read");
        List<AcaraMuktamar13Dto.Acara> daftar = semuaAcara(false).stream().map(this::acara).toList();
        return new AcaraMuktamar13Dto.HalamanAcara(daftar, jumlah(Kelompok.PESERTA, null), jumlah(Kelompok.PENINJAU, null));
    }

    public AcaraMuktamar13Dto.Acara simpanAcara(Jwt jwt, Long id, AcaraMuktamar13Dto.SimpanAcara req) {
        Akses.wajib(jwt, "muktamar13.read");
        String nama = req == null || req.nama() == null ? "" : req.nama().strip();
        if (nama.isEmpty()) {
            throw salah("Nama acara wajib diisi.");
        }
        if (nama.length() > 150) {
            throw salah("Nama acara maksimal 150 karakter.");
        }
        String tempat = req.tempat() == null || req.tempat().isBlank() ? null : req.tempat().strip();
        if (tempat != null && tempat.length() > 150) {
            throw salah("Tempat maksimal 150 karakter.");
        }
        String komisi = req.komisi() == null || req.komisi().isBlank() ? null : req.komisi().strip().toUpperCase(Locale.ROOT);
        if (komisi != null && !PesertaMuktamar13Service.KOMISI.containsKey(komisi)) {
            throw salah("Komisi tidak valid.");
        }
        String waktuDb = keDb(req.waktuMulai());
        if (id == null) {
            jdbc.update("insert into " + ACARA + " (nama, waktu_mulai, tempat, komisi, aktif, dibuat_oleh, created_at, updated_at) "
                    + "values (?, ?, ?, ?, 1, ?, now(), now())", nama, waktuDb, tempat, komisi, jwt.getSubject());
            Long baru = jdbc.queryForObject("select last_insert_id()", Long.class);
            return acara(acaraData(baru == null ? 0 : baru));
        }
        acaraData(id);
        jdbc.update("update " + ACARA + " set nama = ?, waktu_mulai = ?, tempat = ?, komisi = ?, aktif = ?, updated_at = now() where id = ?",
                nama, waktuDb, tempat, komisi, req.aktif() == null || req.aktif(), id);
        return acara(acaraData(id));
    }

    public String aktif(Jwt jwt, long id) {
        Akses.wajib(jwt, "muktamar13.read");
        AcaraData a = acaraData(id);
        jdbc.update("update " + ACARA + " set aktif = ?, updated_at = now() where id = ?", !a.aktif(), id);
        return "Acara \"" + a.nama() + "\" " + (a.aktif() ? "dinonaktifkan." : "diaktifkan.");
    }

    public String hapusAcara(Jwt jwt, long id) {
        Akses.wajib(jwt, "muktamar13.delete");
        AcaraData a = acaraData(id);
        Integer n = jdbc.queryForObject("select count(*) from " + KEHADIRAN + " where acara_id = ?", Integer.class, id);
        if (n != null && n > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "SUDAH_ADA_KEHADIRAN",
                    "Acara \"" + a.nama() + "\" sudah punya data kehadiran, jadi tidak bisa dihapus. Nonaktifkan saja.");
        }
        jdbc.update("delete from " + ACARA + " where id = ?", id);
        return "Acara \"" + a.nama() + "\" dihapus.";
    }

    /** Kehadiran satu acara (urut waktu check-in); pendaftar yang sudah dihapus tetap tercatat. */
    @Transactional(readOnly = true)
    public byte[] eksporAcara(Jwt jwt, long id) {
        Akses.wajib(jwt, "muktamar13.read");
        AcaraData a = acaraData(id);
        List<Object[]> baris = new ArrayList<>();
        int n = 1;
        for (var k : jdbc.queryForList("select * from " + KEHADIRAN + " where acara_id = ? order by checked_in_at, id", id)) {
            Pendaftar p = pendaftarKehadiran(k);
            AcaraMuktamar13Dto.Baris r = p == null
                    ? new AcaraMuktamar13Dto.Baris(null, "-", kosong(k.get("nama_lengkap")) ? "(data pendaftar sudah dihapus)" : teks(k.get("nama_lengkap")),
                    kosong(k.get("npa")) ? "-" : teks(k.get("npa")), null, "-")
                    : ringkasKehadiran(k, p);
            baris.add(new Object[]{n++, r.jenis(), r.nama(), r.identitas(), r.keterangan(), tanggal(iso((Timestamp) k.get("checked_in_at"))),
                    kosong(k.get("checked_in_by")) ? "-" : teks(k.get("checked_in_by"))});
        }
        return KelompokMuktamar13Service.xlsx(potong(a.nama()), new String[]{"No", "Kelompok", "Nama Lengkap", "Kode / NPA", "Keterangan",
                "Waktu Check-in (WIB)", "Petugas"}, baris);
    }

    public static String slug(String s) {
        return s == null ? "umum" : s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }

    // ------------------------------------------------------------------ check-in

    @Transactional(readOnly = true)
    public AcaraMuktamar13Dto.HalamanCheckin halamanCheckin(Jwt jwt, Long acaraId) {
        Akses.wajib(jwt, "muktamar13.checkin");
        AcaraData a = acaraTerpilih(acaraId);
        return new AcaraMuktamar13Dto.HalamanCheckin(a == null ? null : acara(a), semuaAcara(true).stream().map(this::acara).toList(), ringkasan(a));
    }

    /** belum: daftar yang belum check-in (umum atau di acara terpilih); selain itu daftar yang sudah, terbaru dulu. */
    @Transactional(readOnly = true)
    public List<AcaraMuktamar13Dto.Baris> data(Jwt jwt, Long acaraId, boolean belum) {
        Akses.wajib(jwt, "muktamar13.checkin");
        AcaraData a = acaraTerpilih(acaraId);
        return belum ? belum(a) : daftar(a);
    }

    @Transactional(readOnly = true)
    public byte[] ekspor(Jwt jwt, Long acaraId, boolean belum) {
        Akses.wajib(jwt, "muktamar13.checkin");
        Akses.wajib(jwt, "muktamar13.read");
        AcaraData a = acaraTerpilih(acaraId);
        if (!belum && a != null) {
            return eksporAcara(jwt, a.id());
        }
        List<Object[]> baris = new ArrayList<>();
        int n = 1;
        if (belum) {
            for (var r : belum(a)) {
                baris.add(new Object[]{n++, r.jenis(), r.nama(), r.identitas(), r.keterangan()});
            }
            return KelompokMuktamar13Service.xlsx("Belum check-in", new String[]{"No", "Kelompok", "Nama Lengkap", "Kode / NPA", "Keterangan"}, baris);
        }
        List<Pendaftar> semua = new ArrayList<>();
        for (Kelompok k : Kelompok.UMUM) {
            semua.addAll(pendaftar(k, "checked_in_at is not null", null));
        }
        semua.sort(Comparator.comparing((Pendaftar p) -> (Timestamp) p.data().get("checked_in_at")).thenComparing(Pendaftar::id));
        for (Pendaftar p : semua) {
            var r = ringkas(p, (Timestamp) p.data().get("checked_in_at"));
            baris.add(new Object[]{n++, r.jenis(), r.nama(), r.identitas(), r.keterangan(), tanggal(r.waktu()),
                    kosong(p.data().get("checked_in_by")) ? "-" : teks(p.data().get("checked_in_by"))});
        }
        return KelompokMuktamar13Service.xlsx("Check-in", new String[]{"No", "Kelompok", "Nama Lengkap", "Kode / NPA", "Keterangan", "Waktu Check-in (WIB)",
                "Petugas"}, baris);
    }

    public AcaraMuktamar13Dto.HasilCheckin checkin(Jwt jwt, AcaraMuktamar13Dto.Checkin req) {
        Akses.wajib(jwt, "muktamar13.checkin");
        String kode = req == null || req.kode() == null ? "" : req.kode().strip();
        if (kode.isEmpty()) {
            throw salah("Masukkan kode tiket atau NPA.");
        }
        if (kode.length() > 30) {
            throw salah("Kode tiket atau NPA terlalu panjang.");
        }
        AcaraData acara = acaraTerpilih(req.acaraId());
        if (req.acaraId() != null && acara == null) {
            throw salah("Acara tidak ditemukan atau sudah dinonaktifkan.");
        }
        Pendaftar p = cari(kode);
        if (p == null) {
            return new AcaraMuktamar13Dto.HasilCheckin("tidak_ditemukan", kode, null, null, null, null, null, acara == null ? null : acara.nama(), null);
        }
        String petugas = jwt.getSubject();
        if (acara != null && !p.peserta() && p.npa() != null) {
            List<Map<String, Object>> l = jdbc.queryForList("select * from " + PesertaMuktamar13Service.PESERTA + " where npa = ? limit 1", p.npa());
            if (!l.isEmpty()) {
                p = new Pendaftar(kelompokPeserta(l.getFirst()), l.getFirst());
            }
        }
        if (acara != null && !bolehAcara(p)) {
            return hasil("bukan_peserta", kode, ringkas(p, null), acara.nama(), null);
        }
        if (acara != null && acara.komisi() != null && !(p.peserta() && acara.komisi().equals(teks(p.data().get("komisi"))))) {
            return hasil("beda_komisi", kode, ringkas(p, null), acara.nama(), acara.komisi());
        }
        boolean baru = false;
        if (acara != null) {
            List<Map<String, Object>> ada = kehadiran(acara.id(), p);
            if (ada.isEmpty()) {
                try {
                    jdbc.update("insert into " + KEHADIRAN + " (acara_id, pendaftar_type, pendaftar_id, npa, nama_lengkap, checked_in_at, checked_in_by, "
                                    + "created_at, updated_at) values (?, ?, ?, ?, ?, now(), ?, now(), now())", acara.id(), p.kelompok().morph, p.id(), p.npa(),
                            p.data().get("nama_lengkap"), petugas);
                    baru = true;
                } catch (DuplicateKeyException e) {
                    // Dua petugas memindai bersamaan: yang lain sudah mencatat.
                }
            }
        }
        boolean sudahUmum = p.data().get("checked_in_at") != null;
        if (!sudahUmum) {
            jdbc.update("update " + p.kelompok().tabel + " set checked_in_at = now(), checked_in_by = ? where id = ? and checked_in_at is null", petugas, p.id());
        }
        Pendaftar segar = new Pendaftar(p.kelompok(), jdbc.queryForList("select * from " + p.kelompok().tabel + " where id = ?", p.id()).getFirst());
        Timestamp waktu = acara != null ? (Timestamp) kehadiran(acara.id(), p).getFirst().get("checked_in_at") : (Timestamp) segar.data().get("checked_in_at");
        boolean sudah = acara != null ? !baru : sudahUmum;
        log.info("Check-in Muktamar XIII {} {} ({}) acara {} oleh {}: {}", p.kelompok().kunci, p.id(), kode, acara == null ? "-" : acara.id(), petugas,
                sudah ? "sudah" : "berhasil");
        return hasil(sudah ? "sudah" : "berhasil", kode, ringkas(segar, waktu), acara == null ? null : acara.nama(), null);
    }

    private static AcaraMuktamar13Dto.HasilCheckin hasil(String status, String kode, AcaraMuktamar13Dto.Baris r, String acara, String komisi) {
        return new AcaraMuktamar13Dto.HasilCheckin(status, kode, r.jenis(), r.nama(), r.identitas(), r.keterangan(), r.waktu(), acara, komisi);
    }

    // ------------------------------------------------------------------ pencarian pendaftar

    /** Kode tiket 8 karakter menurut awalannya, selain itu NPA: peserta → penggembira anggota → panitia → Tasykil LHK anggota. */
    Pendaftar cari(String masukan) {
        String kode = masukan.strip().toUpperCase(Locale.ROOT);
        if (KODE.matcher(kode).matches()) {
            Kelompok k = switch (kode.substring(0, 2)) {
                case TiketMuktamar13.PESERTA, TiketMuktamar13.PENINJAU -> Kelompok.PESERTA;
                case TiketMuktamar13.PENGGEMBIRA -> Kelompok.PENGGEMBIRA;
                case TiketMuktamar13.UNDANGAN -> Kelompok.UNDANGAN;
                case TiketMuktamar13.PANITIA -> Kelompok.PANITIA;
                case TiketMuktamar13.TASYKIL_LHK -> Kelompok.TASYKIL_LHK;
                default -> null;
            };
            if (k != null) {
                List<Map<String, Object>> l = jdbc.queryForList("select * from " + k.tabel + " where kode_tiket = ?", kode);
                if (!l.isEmpty()) {
                    return new Pendaftar(k == Kelompok.PESERTA ? kelompokPeserta(l.getFirst()) : k, l.getFirst());
                }
            }
        }
        String npa = masukan.strip();
        List<Map<String, Object>> l = jdbc.queryForList("select * from " + PesertaMuktamar13Service.PESERTA + " where npa = ? limit 1", npa);
        if (!l.isEmpty()) {
            return new Pendaftar(kelompokPeserta(l.getFirst()), l.getFirst());
        }
        for (Object[] x : new Object[][]{{Kelompok.PENGGEMBIRA, " and kategori = 'ANGGOTA'"}, {Kelompok.PANITIA, ""}, {Kelompok.TASYKIL_LHK, " and kategori = 'ANGGOTA'"}}) {
            Kelompok k = (Kelompok) x[0];
            l = jdbc.queryForList("select * from " + k.tabel + " where npa = ?" + x[1] + " limit 1", npa);
            if (!l.isEmpty()) {
                return new Pendaftar(k, l.getFirst());
            }
        }
        return null;
    }

    private static Kelompok kelompokPeserta(Map<String, Object> r) {
        return PesertaMuktamar13Service.PENINJAU_.equals(teks(r.get("status"))) ? Kelompok.PENINJAU : Kelompok.PESERTA;
    }

    private static boolean bolehAcara(Pendaftar p) {
        if (p.peserta()) {
            return true;
        }
        Object hs = p.data().get("hak_suara");
        return p.kelompok() == Kelompok.PANITIA && hs != null && (hs instanceof Boolean b ? b : ((Number) hs).intValue() != 0);
    }

    private List<Map<String, Object>> kehadiran(long acaraId, Pendaftar p) {
        return jdbc.queryForList("select * from " + KEHADIRAN + " where acara_id = ? and pendaftar_type = ? and pendaftar_id = ?", acaraId, p.kelompok().morph,
                p.id());
    }

    private Pendaftar pendaftarKehadiran(Map<String, Object> k) {
        String morph = teks(k.get("pendaftar_type"));
        Kelompok kel = Kelompok.UMUM.stream().filter(x -> x.morph.equals(morph)).findFirst().orElse(null);
        if (kel == null) {
            return null;
        }
        List<Map<String, Object>> l = jdbc.queryForList("select * from " + kel.tabel + " where id = ?", ((Number) k.get("pendaftar_id")).longValue());
        if (l.isEmpty()) {
            return null;
        }
        return new Pendaftar(kel == Kelompok.PESERTA ? kelompokPeserta(l.getFirst()) : kel, l.getFirst());
    }

    // ------------------------------------------------------------------ rekap & daftar

    /** Kelompok yang dihitung: umum = semua; acara = peserta & peninjau (+ panitia ber-hak suara bila bukan acara komisi). */
    private static List<Kelompok> kelompokUntuk(AcaraData a) {
        if (a == null) {
            return Kelompok.UMUM;
        }
        return a.komisi() == null ? List.of(Kelompok.PESERTA, Kelompok.PENINJAU, Kelompok.PANITIA_SUARA) : List.of(Kelompok.PESERTA, Kelompok.PENINJAU);
    }

    private record Saring(String where, Object[] args) {
    }

    private static Saring saring(Kelompok k, AcaraData a, String tambahan, Object... argsTambahan) {
        List<String> s = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (k.syarat != null) {
            s.add(k.syarat);
        }
        if (a != null && a.komisi() != null) {
            s.add("komisi = ?");
            args.add(a.komisi());
        }
        if (tambahan != null) {
            s.add(tambahan);
            args.addAll(List.of(argsTambahan));
        }
        return new Saring(s.isEmpty() ? "" : " where " + String.join(" and ", s), args.toArray());
    }

    List<AcaraMuktamar13Dto.Kelompok> ringkasan(AcaraData a) {
        List<AcaraMuktamar13Dto.Kelompok> hasil = new ArrayList<>();
        for (Kelompok k : kelompokUntuk(a)) {
            Saring s = saring(k, a, null);
            int total = hitung("select count(*) from " + k.tabel + s.where(), s.args());
            int hadir;
            if (a == null) {
                Saring h = saring(k, null, "checked_in_at is not null");
                hadir = hitung("select count(*) from " + k.tabel + h.where(), h.args());
            } else {
                List<Object> args = new ArrayList<>(List.of(a.id(), k.morph));
                args.addAll(List.of(s.args()));
                hadir = hitung("select count(*) from " + KEHADIRAN + " where acara_id = ? and pendaftar_type = ? and pendaftar_id in (select id from " + k.tabel
                        + s.where() + ")", args.toArray());
            }
            hasil.add(new AcaraMuktamar13Dto.Kelompok(k.kunci, k.label, total, hadir));
        }
        return hasil;
    }

    private List<AcaraMuktamar13Dto.Baris> belum(AcaraData a) {
        List<AcaraMuktamar13Dto.Baris> baris = new ArrayList<>();
        for (Kelompok k : kelompokUntuk(a)) {
            List<Pendaftar> l = a == null ? pendaftar(k, "checked_in_at is null", null)
                    : pendaftar(k, "id not in (select pendaftar_id from " + KEHADIRAN + " where acara_id = ? and pendaftar_type = ?)", a, a.id(), k.morph);
            for (Pendaftar p : l) {
                var r = ringkas(p, null);
                baris.add(new AcaraMuktamar13Dto.Baris("", r.jenis(), r.nama(), r.identitas(), p.npa() == null ? "" : p.npa(), r.keterangan()));
            }
        }
        baris.sort(Comparator.comparing(r -> teks(r.nama()).toLowerCase(Locale.ROOT)));
        return baris;
    }

    private List<AcaraMuktamar13Dto.Baris> daftar(AcaraData a) {
        Stream<AcaraMuktamar13Dto.Baris> s;
        if (a != null) {
            s = jdbc.queryForList("select * from " + KEHADIRAN + " where acara_id = ?", a.id()).stream().map(k -> {
                Pendaftar p = pendaftarKehadiran(k);
                return p == null ? null : ringkasKehadiran(k, p);
            }).filter(java.util.Objects::nonNull);
        } else {
            List<AcaraMuktamar13Dto.Baris> l = new ArrayList<>();
            for (Kelompok k : Kelompok.UMUM) {
                for (Pendaftar p : pendaftar(k, "checked_in_at is not null", null)) {
                    l.add(ringkas(p, (Timestamp) p.data().get("checked_in_at")));
                }
            }
            s = l.stream();
        }
        return s.sorted(Comparator.comparing((AcaraMuktamar13Dto.Baris r) -> r.waktu() == null ? "" : r.waktu()).reversed()).toList();
    }

    private List<Pendaftar> pendaftar(Kelompok k, String tambahan, AcaraData a, Object... argsTambahan) {
        Saring s = saring(k, a, tambahan, argsTambahan);
        return jdbc.queryForList("select * from " + k.tabel + s.where(), s.args()).stream()
                .map(r -> new Pendaftar(k == Kelompok.PESERTA || k == Kelompok.PENINJAU ? kelompokPeserta(r) : k == Kelompok.PANITIA_SUARA ? Kelompok.PANITIA : k, r))
                .toList();
    }

    private AcaraMuktamar13Dto.Baris ringkasKehadiran(Map<String, Object> k, Pendaftar p) {
        var r = ringkas(p, (Timestamp) k.get("checked_in_at"));
        String npaK = kosong(k.get("npa")) ? null : teks(k.get("npa"));
        if (npaK != null && !npaK.equals(p.npa())) {
            return new AcaraMuktamar13Dto.Baris(r.waktu(), r.jenis(), teks(k.get("nama_lengkap")), npaK, npaK,
                    r.keterangan() + " · sudah diganti " + teks(p.data().get("nama_lengkap")));
        }
        return new AcaraMuktamar13Dto.Baris(r.waktu(), r.jenis(), r.nama(), r.identitas(), npaK != null ? npaK : p.npa() == null ? "" : p.npa(), r.keterangan());
    }

    /** Ringkasan satu pendaftar (Muktamar13Kelompok::ringkas). */
    static AcaraMuktamar13Dto.Baris ringkas(Pendaftar p, Timestamp waktu) {
        Map<String, Object> m = p.data();
        String jenis;
        String ket;
        String wilayah = Stream.of("nama_pc", "nama_pd", "nama_pw").map(m::get).filter(x -> !kosong(x)).map(x -> " · " + x).reduce("", String::concat);
        switch (p.kelompok()) {
            case PESERTA, PENINJAU -> {
                jenis = PesertaMuktamar13Service.labelStatus(teks(m.get("status")));
                String u = PesertaMuktamar13Service.labelUtusan(str(m.get("utusan")), str(m.get("nama_pw")), str(m.get("nama_pd")), str(m.get("nama_pc")));
                ket = PesertaMuktamar13Service.labelKomisi(str(m.get("komisi"))) + (u == null ? "" : " · Utusan " + u);
            }
            case UNDANGAN -> {
                jenis = "Undangan";
                ket = ("OTONOM".equals(m.get("kategori")) ? "Otonom" : "Umum") + " · " + teks(m.get("delegasi"));
            }
            case PANITIA, PANITIA_SUARA -> {
                jenis = "Panitia";
                Object hs = m.get("hak_suara");
                boolean suara = hs != null && (hs instanceof Boolean b ? b : ((Number) hs).intValue() != 0);
                ket = (suara ? "Hak suara · " : "") + ("NON_PEMUDI".equals(m.get("kategori")) ? "Non-Pemudi · " : "")
                        + PanitiaMuktamar13Service.labelBagian(str(m.get("bagian"))) + wilayah;
            }
            case TASYKIL_LHK -> {
                jenis = "Tasykil LHK";
                ket = ("ANGGOTA".equals(m.get("kategori")) ? "Anggota" : "Alumni Pemudi") + " · " + teks(m.get("nama_lhk")) + " · " + teks(m.get("amanah"));
            }
            default -> {
                jenis = "Penggembira";
                ket = ("ANGGOTA".equals(m.get("kategori")) ? "Anggota" : "Simpatisan") + wilayah;
            }
        }
        String identitas = p.peserta() ? teks(m.get("npa"))
                : Stream.of("kode_tiket", "npa", "npa_niat").map(m::get).filter(x -> !kosong(x)).map(Object::toString).findFirst().orElse("-");
        Timestamp w = waktu != null ? waktu : (Timestamp) m.get("checked_in_at");
        return new AcaraMuktamar13Dto.Baris(iso(w), jenis, teks(m.get("nama_lengkap")), identitas, p.npa() == null ? "" : p.npa(), ket);
    }

    // ------------------------------------------------------------------ bantuan

    private AcaraMuktamar13Dto.Acara acara(AcaraData a) {
        List<AcaraMuktamar13Dto.Kelompok> r = ringkasan(a);
        int jumlah = hitung("select count(*) from " + KEHADIRAN + " where acara_id = ?", a.id());
        return new AcaraMuktamar13Dto.Acara(a.id(), a.nama(), a.waktuMulai(), a.tempat(), a.komisi(), a.aktif(), a.dibuatOleh(), r,
                r.stream().mapToInt(AcaraMuktamar13Dto.Kelompok::hadir).sum(), jumlah);
    }

    private static final String SELECT_ACARA = "select id, nama, date_format(waktu_mulai, '%Y-%m-%d %H:%i:%s') as waktu, tempat, komisi, aktif, dibuat_oleh from "
            + ACARA;

    private List<AcaraData> semuaAcara(boolean hanyaAktif) {
        return jdbc.query(SELECT_ACARA + (hanyaAktif ? " where aktif = 1" : "") + " order by " + (hanyaAktif ? "" : "aktif desc, ")
                + "waktu_mulai is null, waktu_mulai, id", (rs, i) -> new AcaraData(rs.getLong("id"), rs.getString("nama"), keWib(rs.getString("waktu")),
                rs.getString("tempat"), rs.getString("komisi"), rs.getBoolean("aktif"), rs.getString("dibuat_oleh")));
    }

    private AcaraData acaraData(long id) {
        List<AcaraData> l = jdbc.query(SELECT_ACARA + " where id = ?", (rs, i) -> new AcaraData(rs.getLong("id"), rs.getString("nama"),
                keWib(rs.getString("waktu")), rs.getString("tempat"), rs.getString("komisi"), rs.getBoolean("aktif"), rs.getString("dibuat_oleh")), id);
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Acara tidak ditemukan.");
        }
        return l.getFirst();
    }

    /** Acara aktif yang dipilih petugas; null bila tidak dipilih / tidak aktif lagi. */
    private AcaraData acaraTerpilih(Long id) {
        if (id == null) {
            return null;
        }
        List<AcaraData> l = semuaAcara(true).stream().filter(a -> a.id() == id).toList();
        return l.isEmpty() ? null : l.getFirst();
    }

    /**
     * waktu_mulai berisi jam dinding WIB (aplikasi lama menyimpan Carbon Asia/Jakarta apa adanya ke kolom datetime), jadi tidak dikonversi:
     * "yyyy-MM-dd HH:mm:ss" → "yyyy-MM-ddTHH:mm".
     */
    static String keWib(String db) {
        return db == null ? null : LocalDateTime.parse(db, SQL).format(LOKAL);
    }

    /** "yyyy-MM-ddTHH:mm" WIB → "yyyy-MM-dd HH:mm:ss" untuk kolom datetime; kosong = null. */
    static String keDb(String wib) {
        if (wib == null || wib.isBlank()) {
            return null;
        }
        try {
            String s = wib.strip();
            return LocalDateTime.parse(s.length() > 16 ? s.substring(0, 16) : s, LOKAL).format(SQL);
        } catch (DateTimeParseException e) {
            throw salah("Waktu mulai tidak valid.");
        }
    }

    private int jumlah(Kelompok k, AcaraData a) {
        Saring s = saring(k, a, null);
        return hitung("select count(*) from " + k.tabel + s.where(), s.args());
    }

    private int hitung(String sql, Object... args) {
        Integer n = args.length == 0 ? jdbc.queryForObject(sql, Integer.class) : jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    private static boolean kosong(Object o) {
        return o == null || o.toString().isBlank();
    }

    private static String str(Object o) {
        return o == null ? null : o.toString();
    }

    private static String potong(String s) {
        String x = s.replaceAll("[\\\\/?*\\[\\]:]", " ");
        return x.length() > 31 ? x.substring(0, 31) : x;
    }
}

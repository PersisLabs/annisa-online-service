package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.Muktamar13Dto;
import id.or.persis.pemudi.annisaservice.dto.muktamar13.PesertaMuktamar13Dto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;

import static id.or.persis.pemudi.annisaservice.service.muktamar13.PanitiaMuktamar13Service.iso;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PanitiaMuktamar13Service.tanggal;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.salah;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.setelahCommit;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.sudah;
import static id.or.persis.pemudi.annisaservice.service.muktamar13.PendaftaranMuktamar13Service.teks;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 10.25
 */

/**
 * Peserta & peninjau utusan Muktamar XIII: pendaftaran diri, tambah oleh admin wilayah (dengan kuota utusan), data admin, name tag,
 * kirim ulang name tag, pengingat foto, dan pergantian utusan (port Muktamar13PesertaController, Muktamar13AdminController,
 * Muktamar13PergantianController).
 */
@Slf4j
@Service
@Transactional
public class PesertaMuktamar13Service {

    static final String PESERTA = "t_muktamar13_peserta";
    static final String PERGANTIAN = "t_muktamar13_pergantian";
    public static final String PESERTA_ = "peserta";
    public static final String PENINJAU_ = "peninjau";
    public static final String LHK = "LHK";
    public static final String NAMA_LHK = "Lembaga Himpunan & Komunitas";
    static final int MAKS_TAMBAH = 200;
    private static final List<String> TINGKAT = List.of("PW", "PD", "PC");

    public static final Map<String, String> KOMISI = new LinkedHashMap<>();

    static {
        KOMISI.put("A", "Qanun Asasi & Qanun Dakhili (QA-QD)");
        KOMISI.put("B", "Program Jihad");
        KOMISI.put("C", "Kriteria Pemilihan");
    }

    private final JdbcTemplate jdbc;
    private final PenjagaPublik penjaga;
    private final TiketMuktamar13 tiket;
    private final NotifikasiMuktamar13 notifikasi;
    private final KuotaMuktamar13Service kuota;
    private final StorageService storage;
    private final Executor latar;
    private final String waktu;
    private final String tempat;

    public PesertaMuktamar13Service(JdbcTemplate jdbc, PenjagaPublik penjaga, TiketMuktamar13 tiket, NotifikasiMuktamar13 notifikasi,
                                    KuotaMuktamar13Service kuota, StorageService storage,
                                    @Qualifier("applicationTaskExecutor") Executor latar,
                                    @Value("${annisa.muktamar13.waktu:}") String waktu, @Value("${annisa.muktamar13.tempat:}") String tempat) {
        this.jdbc = jdbc;
        this.penjaga = penjaga;
        this.tiket = tiket;
        this.notifikasi = notifikasi;
        this.kuota = kuota;
        this.storage = storage;
        this.latar = latar;
        this.waktu = waktu;
        this.tempat = tempat;
    }

    // ------------------------------------------------------------------ label

    public static String labelStatus(String status) {
        return PENINJAU_.equals(status) ? "Peninjau" : "Peserta";
    }

    public static String labelKomisi(String kode) {
        return kode != null && KOMISI.containsKey(kode) ? "Komisi " + kode + " - " + KOMISI.get(kode) : "-";
    }

    public static String labelUtusan(String utusan, String namaPw, String namaPd, String namaPc) {
        if (LHK.equals(utusan)) {
            return NAMA_LHK + " (" + LHK + ")";
        }
        String nama = switch (utusan == null ? "" : utusan) {
            case "PW" -> namaPw;
            case "PD" -> namaPd;
            case "PC" -> namaPc;
            default -> null;
        };
        return utusan == null || !TINGKAT.contains(utusan) ? null : (utusan + " " + (nama == null ? "" : nama)).strip();
    }

    /** Status dari path: peserta / peninjau; selain itu ditolak. */
    public static String status(String s) {
        String x = s == null ? "" : s.strip().toLowerCase(Locale.ROOT);
        if (!PESERTA_.equals(x) && !PENINJAU_.equals(x)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Halaman tidak ditemukan.");
        }
        return x;
    }

    // ------------------------------------------------------------------ pendaftaran diri

    @Transactional(readOnly = true)
    public PesertaMuktamar13Dto.Halaman halaman(Jwt jwt, String st) {
        String status = status(st);
        Map<String, Object> a = anggotaLogin(jwt);
        Cakupan c = cakupan(jwt, status);
        List<String> tersedia = utusanTersedia(c, status);
        PesertaMuktamar13Dto.Utusan saya = null;
        PesertaMuktamar13Dto.UkuranFoto rendah = null;
        if (a != null) {
            List<PesertaMuktamar13Dto.Utusan> l = jdbc.query(SELECT + " where p.id_anggota = ?", (rs, i) -> utusan(rs), a.get("id_anggota"));
            if (!l.isEmpty()) {
                saya = l.getFirst();
                int[] u = NameTagMuktamar13Pdf.fotoTerlaluKecil(foto(teks(a.get("foto"))));
                rendah = u == null ? null : new PesertaMuktamar13Dto.UkuranFoto(u[0], u[1]);
            }
        }
        return new PesertaMuktamar13Dto.Halaman(status, labelStatus(status), waktu, tempat,
                KOMISI.entrySet().stream().map(e -> new Muktamar13Dto.Opsi(e.getKey(), labelKomisi(e.getKey()))).toList(), saya, rendah, a != null,
                Akses.boleh(jwt, "muktamar13.create"), labelCakupan(c, jwt), tersedia, a == null ? List.of() : pilihanUtusan(a, status, tersedia));
    }

    public Muktamar13Dto.Hasil daftarDiri(Jwt jwt, String st, PesertaMuktamar13Dto.Daftar req) {
        String status = status(st);
        String label = labelStatus(status).toLowerCase(Locale.ROOT);
        Map<String, Object> a = anggotaLogin(jwt);
        if (a == null) {
            throw salah("Akun ini tidak terhubung dengan data anggota.");
        }
        if (Akses.boleh(jwt, "muktamar13.create")) {
            throw salah("Akun admin tidak mendaftar diri sendiri. Gunakan panel Tambah " + labelStatus(status) + ".");
        }
        String utusan = req == null || req.utusan() == null ? "" : req.utusan().strip().toUpperCase(Locale.ROOT);
        String komisi = req == null || req.komisi() == null ? "" : req.komisi().strip().toUpperCase(Locale.ROOT);
        if (utusan.isEmpty()) {
            throw salah("Silakan pilih utusan dari PW, PD, atau PC.");
        }
        if (pilihanUtusan(a, status, utusanTersedia(cakupan(jwt, status), status)).stream().noneMatch(p -> p.tingkat().equals(utusan))) {
            throw salah("Pilihan utusan tidak valid.");
        }
        if (komisi.isEmpty()) {
            throw salah("Silakan pilih komisi.");
        }
        if (!KOMISI.containsKey(komisi)) {
            throw salah("Komisi yang dipilih tidak valid.");
        }
        Terdaftar t = daftarkan(a, komisi, status, null, utusan);
        if (t.galat() != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "KUOTA_PENUH", t.galat());
        }
        if (t.kode() == null) {
            throw sudah("Anti sudah terdaftar sebagai " + labelStatus(t.statusAda()).toLowerCase(Locale.ROOT) + " Muktamar XIII.");
        }
        return new Muktamar13Dto.Hasil(t.kode(), teks(a.get("nama_lengkap")),
                "Alhamdulillah, pendaftaran sebagai " + label + " berhasil. Notifikasi telah dikirim ke WhatsApp dan email anti.");
    }

    public Muktamar13Dto.Hasil ubahKomisi(Jwt jwt, String st, PesertaMuktamar13Dto.UbahKomisi req) {
        String status = status(st);
        Map<String, Object> a = anggotaLogin(jwt);
        List<Map<String, Object>> l = a == null ? List.of()
                : jdbc.queryForList("select id, kode_tiket, komisi from " + PESERTA + " where id_anggota = ? and status = ? for update", a.get("id_anggota"),
                status);
        if (l.isEmpty()) {
            throw salah("Anti belum terdaftar sebagai " + labelStatus(status).toLowerCase(Locale.ROOT) + " Muktamar XIII.");
        }
        String komisi = req == null || req.komisi() == null ? "" : req.komisi().strip().toUpperCase(Locale.ROOT);
        if (komisi.isEmpty()) {
            throw salah("Silakan pilih komisi.");
        }
        if (!KOMISI.containsKey(komisi)) {
            throw salah("Komisi yang dipilih tidak valid.");
        }
        Map<String, Object> p = l.getFirst();
        String lama = teks(p.get("komisi"));
        String kode = teks(p.get("kode_tiket"));
        if (komisi.equals(lama)) {
            return new Muktamar13Dto.Hasil(kode, teks(a.get("nama_lengkap")), "Tidak ada perubahan, anti tetap di " + labelKomisi(lama) + ".");
        }
        long id = ((Number) p.get("id")).longValue();
        jdbc.update("update " + PESERTA + " set komisi = ?, updated_at = now() where id = ?", komisi, id);
        setelahCommit(() -> latar.execute(() -> kirimPendaftaran(id, labelKomisi(lama))));
        return new Muktamar13Dto.Hasil(kode, teks(a.get("nama_lengkap")),
                "Komisi berhasil diganti menjadi " + labelKomisi(komisi) + ". Notifikasi telah dikirim ke WhatsApp dan email anti.");
    }

    // ------------------------------------------------------------------ tambah oleh admin wilayah

    @Transactional(readOnly = true)
    public List<PesertaMuktamar13Dto.Calon> cari(Jwt jwt, String st, String q) {
        String status = status(st);
        Akses.wajib(jwt, "muktamar13.create");
        String kata = q == null ? "" : q.strip();
        Cakupan c = cakupan(jwt, status);
        if (kata.length() < 3 || c == null) {
            return List.of();
        }
        List<String> tersedia = utusanTersedia(c, status);
        String like = kata.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        List<Object> args = new ArrayList<>(List.of(like + "%", "%" + like + "%"));
        String where = " where a.deleted_at is null and (a.npa like ? or a.nama_lengkap like ?)" + c.where(args);
        List<Map<String, Object>> semua = jdbc.queryForList(SELECT_ANGGOTA + where + " order by a.nama_lengkap limit 15", args.toArray());
        Map<String, String> terdaftar = new LinkedHashMap<>();
        if (!semua.isEmpty()) {
            List<Object> ids = semua.stream().map(m -> m.get("id_anggota")).toList();
            jdbc.query("select id_anggota, status, komisi from " + PESERTA + " where id_anggota in (" + String.join(",", ids.stream().map(x -> "?").toList())
                    + ")", rs -> {
                terdaftar.put(rs.getString("id_anggota"), labelStatus(rs.getString("status")) + " · " + labelKomisi(rs.getString("komisi")));
            }, ids.toArray());
        }
        String lhk = tersedia.contains(LHK) ? NAMA_LHK : null;
        return semua.stream().map(a -> {
            Map<String, PesertaMuktamar13Dto.RingkasanKuota> k = new LinkedHashMap<>();
            for (var p : pilihanUtusan(a, status, tersedia)) {
                k.put(p.tingkat(), new PesertaMuktamar13Dto.RingkasanKuota(p.kuota(), p.terpakai(), p.sisa()));
            }
            return new PesertaMuktamar13Dto.Calon(teks(a.get("id_anggota")), teks(a.get("npa")), teks(a.get("nama_lengkap")), teks(a.get("no_telpon")),
                    teks(a.get("email")), teks(a.get("status_aktif")), teks(a.get("nama_pc")), teks(a.get("nama_pd")), teks(a.get("nama_pw")), lhk, k,
                    terdaftar.get(teks(a.get("id_anggota"))));
        }).toList();
    }

    public PesertaMuktamar13Dto.HasilTambah tambah(Jwt jwt, String st, PesertaMuktamar13Dto.Tambah req) {
        String status = status(st);
        Akses.wajib(jwt, "muktamar13.create");
        String label = labelStatus(status).toLowerCase(Locale.ROOT);
        Cakupan c = cakupan(jwt, status);
        List<String> tersedia = utusanTersedia(c, status);
        List<PesertaMuktamar13Dto.BarisTambah> daftar = req == null || req.peserta() == null ? List.of() : req.peserta();
        if (daftar.isEmpty()) {
            throw salah("Daftar " + label + " masih kosong.");
        }
        if (daftar.size() > MAKS_TAMBAH) {
            throw salah("Maksimal " + MAKS_TAMBAH + " " + label + " sekali simpan.");
        }
        Set<String> unik = new LinkedHashSet<>();
        for (var b : daftar) {
            if (b == null || b.idAnggota() == null || b.idAnggota().isBlank()) {
                throw salah("Ada baris tanpa anggota.");
            }
            if (!unik.add(b.idAnggota().strip())) {
                throw salah("Ada anggota yang tercantum lebih dari sekali.");
            }
            if (b.komisi() == null || b.komisi().isBlank()) {
                throw salah("Setiap " + label + " wajib memilih komisi.");
            }
            if (!KOMISI.containsKey(b.komisi().strip().toUpperCase(Locale.ROOT))) {
                throw salah("Ada komisi yang tidak valid.");
            }
            if (b.utusan() == null || b.utusan().isBlank()) {
                throw salah("Setiap " + label + " wajib dipilih utusan dari PW, PD, atau PC.");
            }
            if (!tersedia.contains(b.utusan().strip().toUpperCase(Locale.ROOT))) {
                throw salah("Ada pilihan utusan yang tidak valid untuk level akun anti.");
            }
        }
        Map<String, Map<String, Object>> anggota = new LinkedHashMap<>();
        if (c != null) {
            List<Object> args = new ArrayList<>(unik);
            String where = " where a.deleted_at is null and a.id_anggota in (" + String.join(",", unik.stream().map(x -> "?").toList()) + ")" + c.where(args);
            for (var a : jdbc.queryForList(SELECT_ANGGOTA + where, args.toArray())) {
                anggota.put(teks(a.get("id_anggota")), a);
            }
        }
        List<String> berhasil = new ArrayList<>();
        List<String> dilewati = new ArrayList<>();
        for (var b : daftar) {
            Map<String, Object> a = anggota.get(b.idAnggota().strip());
            if (a == null) {
                dilewati.add(b.idAnggota().strip() + " (tidak ditemukan di wilayah anti)");
                continue;
            }
            String nama = teks(a.get("nama_lengkap")) + " (" + teks(a.get("npa"));
            String tingkat = b.utusan().strip().toUpperCase(Locale.ROOT);
            if (!LHK.equals(tingkat) && kosong(a.get("nama_" + tingkat.toLowerCase(Locale.ROOT)))) {
                dilewati.add(nama + ", data " + tingkat + "-nya kosong)");
                continue;
            }
            Terdaftar t = daftarkan(a, b.komisi().strip().toUpperCase(Locale.ROOT), status, jwt.getSubject(), tingkat);
            if (t.kode() != null) {
                berhasil.add(teks(a.get("nama_lengkap")));
            } else if (t.galat() != null) {
                String g = t.galat();
                dilewati.add(nama + ", " + Character.toLowerCase(g.charAt(0)) + g.substring(1).replaceAll("\\.$", "") + ")");
            } else {
                dilewati.add(nama + ", sudah terdaftar" + (t.statusAda() == null ? "" : " sebagai " + labelStatus(t.statusAda()).toLowerCase(Locale.ROOT)) + ")");
            }
        }
        List<String> pesan = new ArrayList<>();
        if (!berhasil.isEmpty()) {
            pesan.add(berhasil.size() + " " + label + " berhasil didaftarkan dan notifikasi dikirim ke WhatsApp & email masing-masing: "
                    + String.join(", ", berhasil) + ".");
        }
        if (!dilewati.isEmpty()) {
            pesan.add(dilewati.size() + " anggota dilewati: " + String.join("; ", dilewati) + ".");
        }
        return new PesertaMuktamar13Dto.HasilTambah(berhasil, dilewati, String.join(" ", pesan));
    }

    // ------------------------------------------------------------------ data admin

    /** status: peserta / peninjau / semua. */
    @Transactional(readOnly = true)
    public List<PesertaMuktamar13Dto.Utusan> daftarAdmin(Jwt jwt, String status) {
        Akses.wajib(jwt, "muktamar13.read");
        Filter f = filter(status, null);
        return jdbc.query(SELECT + f.where() + " order by p.created_at desc, p.id desc", (rs, i) -> utusan(rs), f.args());
    }

    @Transactional(readOnly = true)
    public byte[] ekspor(Jwt jwt, String status, String komisi) {
        Akses.wajib(jwt, "muktamar13.read");
        Filter f = filter(status, komisi);
        List<Object[]> baris = new ArrayList<>();
        int n = 1;
        for (var u : jdbc.query(SELECT + f.where() + " order by p.status, p.komisi, p.nama_lengkap", (rs, i) -> utusan(rs), f.args())) {
            baris.add(new Object[]{n++, u.labelStatus(), u.labelUtusan() == null ? "-" : u.labelUtusan(), u.labelKomisi(), u.npa(), u.nama(), u.noHp(),
                    u.email(), u.pc(), u.pd(), u.pw(), tanggal(u.createdAt())});
        }
        return KelompokMuktamar13Service.xlsx(f.status() == null ? "Peserta & Peninjau" : labelStatus(f.status()), new String[]{"No", "Status", "Utusan",
                "Komisi", "NPA", "Nama Lengkap", "WhatsApp", "Email", "PC", "PD", "PW", "Tanggal Daftar"}, baris);
    }

    @Transactional(readOnly = true)
    public BerkasS3.Unduhan nameTag(Jwt jwt, long id) {
        Akses.wajib(jwt, "muktamar13.read");
        Map<String, Object> r = baris(id);
        String slug = (teks(r.get("npa")) + " " + teks(r.get("nama_lengkap"))).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        return new BerkasS3.Unduhan("name-tag-" + slug + ".pdf", "application/pdf", NameTagMuktamar13Pdf.buat(List.of(kartu(r))));
    }

    @Transactional(readOnly = true)
    public BerkasS3.Unduhan nameTagSemua(Jwt jwt, String status, String komisi) {
        Akses.wajib(jwt, "muktamar13.read");
        Filter f = filter(status, komisi);
        String where = (f.where().isEmpty() ? " where " : f.where() + " and ") + "p.kode_tiket is not null";
        List<Map<String, Object>> semua = jdbc.queryForList(SELECT_KARTU + where + " order by p.nama_pw, p.nama_pd, p.nama_pc, p.nama_lengkap", f.args());
        if (semua.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Belum ada peserta.");
        }
        String dasar = "name-tag-" + (f.status() == null ? "peserta-peninjau" : f.status()) + "-muktamar13"
                + (f.komisi() == null ? "" : "-komisi-" + f.komisi().toLowerCase(Locale.ROOT));
        return NameTagMuktamar13Pdf.paket(semua.stream().map(this::kartu).toList(), dasar);
    }

    /** Name tag publik dari halaman e-tiket (kode PS/PN). */
    @Transactional(readOnly = true)
    public BerkasS3.Unduhan kartu(String kode, String ip) {
        penjaga.periksaCek(ip);
        String k = TiketMuktamar13.rapikan(kode);
        List<Map<String, Object>> l = k == null ? List.of() : jdbc.queryForList(SELECT_KARTU + " where p.kode_tiket = ?", k);
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIKET_TIDAK_ADA", "Tiket tidak ditemukan. Mohon periksa kembali kode tiket.");
        }
        String st = teks(l.getFirst().get("status"));
        return new BerkasS3.Unduhan("kartu-" + st + "-muktamar13-" + k + ".pdf", "application/pdf", NameTagMuktamar13Pdf.buat(List.of(kartu(l.getFirst()))));
    }

    @Transactional(readOnly = true)
    public String kirimNameTag(Jwt jwt, long id) {
        Akses.wajib(jwt, "muktamar13.read");
        Map<String, Object> r = baris(id);
        if (kosong(r.get("email"))) {
            throw salah(teks(r.get("nama_lengkap")) + " belum punya email.");
        }
        latar.execute(() -> kirimUlangNameTag(id));
        log.info("Name tag Muktamar XIII dijadwalkan dikirim ulang: npa {} oleh {}", r.get("npa"), jwt.getSubject());
        return "Name tag sedang dikirim ke " + teks(r.get("email")).strip() + ".";
    }

    @Transactional(readOnly = true)
    public PesertaMuktamar13Dto.Jumlah kirimNameTagSemua(Jwt jwt, String status, String komisi) {
        Akses.wajib(jwt, "muktamar13.read");
        Filter f = filter(status, komisi);
        List<Long> ids = beremail(f);
        if (!ids.isEmpty()) {
            latar.execute(() -> ids.forEach(this::kirimUlangNameTag));
        }
        log.info("Name tag Muktamar XIII dikirim ulang massal: {} orang oleh {}", ids.size(), jwt.getSubject());
        return new PesertaMuktamar13Dto.Jumlah(ids.size(), "Name tag sedang dikirim ke " + ids.size() + " " + f.label()
                + ". Pengiriman berjalan bertahap di latar belakang.");
    }

    /** Pengingat foto profil; hanya yang fotonya belum ada / terlalu kecil yang dikirimi, paling sering sekali sehari per orang. */
    @Transactional(readOnly = true)
    public PesertaMuktamar13Dto.Jumlah pengingatFoto(Jwt jwt, String status, String komisi) {
        Akses.wajib(jwt, "muktamar13.read");
        Filter f = filter(status, komisi);
        List<Long> ids = beremail(f);
        if (!ids.isEmpty()) {
            latar.execute(() -> ids.forEach(this::ingatkanFoto));
        }
        return new PesertaMuktamar13Dto.Jumlah(ids.size(), "Foto " + ids.size() + " " + f.label() + " beremail sedang diperiksa. Yang fotonya terlalu "
                + "kecil atau belum ada akan menerima email pengingat (paling sering sekali sehari).");
    }

    public void hapus(Jwt jwt, long id) {
        Akses.wajib(jwt, "muktamar13.delete");
        if (jdbc.update("delete from " + PESERTA + " where id = ?", id) == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Data tidak ditemukan.");
        }
    }

    // ------------------------------------------------------------------ pergantian

    public static boolean bolehGanti(Jwt jwt) {
        List<String> roles = jwt == null ? null : jwt.getClaimAsStringList("roles");
        return roles != null && (roles.contains("superadmin") || roles.contains("admin_pp") || roles.contains("tasykil_pp"));
    }

    @Transactional(readOnly = true)
    public PesertaMuktamar13Dto.Pengganti cekPengganti(Jwt jwt, long id, String npa) {
        wajibGanti(jwt);
        Map<String, Object> a = calon(baris(id), npa);
        return new PesertaMuktamar13Dto.Pengganti(teks(a.get("npa")), teks(a.get("nama_lengkap")), teks(a.get("no_telpon")), teks(a.get("email")),
                teks(a.get("nama_pc")), teks(a.get("nama_pd")), teks(a.get("nama_pw")));
    }

    public String ganti(Jwt jwt, long id, PesertaMuktamar13Dto.Ganti req) {
        wajibGanti(jwt);
        String npa = req == null || req.npa() == null ? "" : req.npa().strip();
        if (npa.isEmpty()) {
            throw salah("Isi NPA anggota pengganti.");
        }
        if (npa.length() > 30) {
            throw salah("NPA anggota pengganti terlalu panjang.");
        }
        String alasan = req.alasan() == null || req.alasan().isBlank() ? null : req.alasan().strip();
        if (alasan != null && alasan.length() > 255) {
            throw salah("Alasan maksimal 255 karakter.");
        }
        List<Map<String, Object>> l = jdbc.queryForList("select * from " + PESERTA + " where id = ? for update", id);
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Data tidak ditemukan.");
        }
        Map<String, Object> p = l.getFirst();
        Map<String, Object> a = calon(p, npa);
        String status = teks(p.get("status"));
        jdbc.update("insert into " + PERGANTIAN + " (peserta_id, status, komisi, utusan, kode_tiket_lama, id_anggota_lama, npa_lama, nama_lama, no_hp_lama, "
                        + "email_lama, id_anggota_baru, npa_baru, nama_baru, alasan, diganti_oleh, created_at, updated_at) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now(), now())", id, status, p.get("komisi"), p.get("utusan"),
                p.get("kode_tiket"), p.get("id_anggota"), p.get("npa"), p.get("nama_lengkap"), p.get("no_hp"), p.get("email"), a.get("id_anggota"),
                a.get("npa"), a.get("nama_lengkap"), alasan, jwt.getSubject());
        String kode = tiket.buatKode(PENINJAU_.equals(status) ? TiketMuktamar13.PENINJAU : TiketMuktamar13.PESERTA, PESERTA);
        try {
            jdbc.update("update " + PESERTA + " set id_anggota = ?, npa = ?, nama_lengkap = ?, no_hp = ?, email = ?, kd_pw = ?, nama_pw = ?, kd_pd = ?, "
                            + "nama_pd = ?, kd_pc = ?, nama_pc = ?, kode_tiket = ?, checked_in_at = null, checked_in_by = null, nametag_terkirim_at = null, "
                            + "pengingat_foto_at = null, updated_at = now() where id = ?", a.get("id_anggota"), a.get("npa"), a.get("nama_lengkap"),
                    a.get("no_telpon"), a.get("email"), a.get("pw"), a.get("nama_pw"), a.get("pd"), a.get("nama_pd"), a.get("pc"), a.get("nama_pc"), kode, id);
        } catch (DuplicateKeyException e) {
            throw sudah("Anggota pengganti sudah terdaftar sebagai peserta/peninjau.");
        }
        setelahCommit(() -> latar.execute(() -> kirimPendaftaran(id, null)));
        log.info("Pergantian {} Muktamar XIII id {}: {} -> {} oleh {}", status, id, p.get("npa"), a.get("npa"), jwt.getSubject());
        return teks(p.get("nama_lengkap")) + " (" + teks(p.get("npa")) + ") sudah diganti " + teks(a.get("nama_lengkap")) + " (" + teks(a.get("npa")) + "). "
                + "E-tiket baru dikirim ke WhatsApp & email pengganti; tiket lama tidak berlaku lagi.";
    }

    private void wajibGanti(Jwt jwt) {
        Akses.wajib(jwt, "muktamar13.read");
        if (!bolehGanti(jwt)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "FORBIDDEN", Akses.PESAN_DITOLAK);
        }
    }

    private Map<String, Object> calon(Map<String, Object> p, String npa) {
        String n = npa == null ? "" : npa.strip();
        if (n.isEmpty()) {
            throw salah("Isi NPA anggota pengganti.");
        }
        List<Map<String, Object>> l = jdbc.queryForList(SELECT_ANGGOTA + " where a.npa = ? and a.deleted_at is null", n);
        if (l.isEmpty()) {
            throw salah("Anggota dengan NPA " + n + " tidak ditemukan.");
        }
        Map<String, Object> a = l.getFirst();
        String labelSt = labelStatus(teks(p.get("status")));
        if (teks(a.get("id_anggota")).equals(teks(p.get("id_anggota")))) {
            throw salah("Pengganti sama dengan " + labelSt.toLowerCase(Locale.ROOT) + " saat ini.");
        }
        List<Map<String, Object>> ada = jdbc.queryForList("select status, komisi from " + PESERTA + " where id_anggota = ?", a.get("id_anggota"));
        if (!ada.isEmpty()) {
            throw salah(teks(a.get("nama_lengkap")) + " sudah terdaftar sebagai " + labelStatus(teks(ada.getFirst().get("status"))) + " ("
                    + labelKomisi(teks(ada.getFirst().get("komisi"))) + ").");
        }
        String utusan = teks(p.get("utusan"));
        if (TINGKAT.contains(utusan)) {
            String lv = utusan.toLowerCase(Locale.ROOT);
            if (!teks(a.get(lv)).equals(teks(p.get("kd_" + lv)))) {
                throw salah("Slot ini utusan " + labelUtusan(utusan, teks(p.get("nama_pw")), teks(p.get("nama_pd")), teks(p.get("nama_pc")))
                        + "; pengganti harus anggota dari " + utusan + " yang sama.");
            }
        }
        return a;
    }

    // ------------------------------------------------------------------ inti pendaftaran

    /** kode terisi = berhasil; galat terisi = kuota; keduanya null = sudah terdaftar (statusAda). */
    record Terdaftar(String kode, String galat, String statusAda) {
    }

    private Terdaftar daftarkan(Map<String, Object> a, String komisi, String status, String oleh, String utusan) {
        Object idAnggota = a.get("id_anggota");
        List<String> ada = jdbc.queryForList("select status from " + PESERTA + " where id_anggota = ?", String.class, idAnggota);
        if (!ada.isEmpty()) {
            return new Terdaftar(null, null, ada.getFirst());
        }
        if (utusan != null) {
            String kd = LHK.equals(utusan) ? LHK : teks(a.get(utusan.toLowerCase(Locale.ROOT)));
            int batas = kuota.kunci(status, utusan, kd);
            if (kuota.terpakai(status, utusan, kd) >= batas) {
                String wilayah = (utusan + " " + (LHK.equals(utusan) ? NAMA_LHK : teks(a.get("nama_" + utusan.toLowerCase(Locale.ROOT))))).strip();
                String lbl = labelStatus(status).toLowerCase(Locale.ROOT);
                return new Terdaftar(null, batas == 0 ? wilayah + " tidak memiliki kuota utusan " + lbl + "."
                        : "Kuota utusan " + lbl + " " + wilayah + " (" + batas + " orang) sudah terpenuhi.", null);
            }
        }
        String kode = tiket.buatKode(PENINJAU_.equals(status) ? TiketMuktamar13.PENINJAU : TiketMuktamar13.PESERTA, PESERTA);
        try {
            jdbc.update("insert into " + PESERTA + " (kode_tiket, id_anggota, npa, nama_lengkap, no_hp, email, kd_pw, nama_pw, kd_pd, nama_pd, kd_pc, "
                            + "nama_pc, komisi, didaftarkan_oleh, status, utusan, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, "
                            + "now(), now())", kode, idAnggota, a.get("npa"), a.get("nama_lengkap"), a.get("no_telpon"), a.get("email"), a.get("pw"),
                    a.get("nama_pw"), a.get("pd"), a.get("nama_pd"), a.get("pc"), a.get("nama_pc"), komisi, oleh, status, utusan);
        } catch (DuplicateKeyException e) {
            List<String> l = jdbc.queryForList("select status from " + PESERTA + " where id_anggota = ?", String.class, idAnggota);
            return new Terdaftar(null, null, l.isEmpty() ? status : l.getFirst());
        }
        log.info("{} Muktamar XIII {} ({}, utusan {}, oleh {})", labelStatus(status), kode, a.get("npa"), utusan, oleh);
        setelahCommit(() -> latar.execute(() -> kirimPendaftaran(kode)));
        return new Terdaftar(kode, null, null);
    }

    // ------------------------------------------------------------------ notifikasi (latar)

    private void kirimPendaftaran(String kode) {
        List<Map<String, Object>> l = jdbc.queryForList(SELECT_KARTU + " where p.kode_tiket = ?", kode);
        if (!l.isEmpty()) {
            Map<String, Object> r = l.getFirst();
            notifikasi.utusan(penerima(r), null, NameTagMuktamar13Pdf.buat(List.of(kartu(r))));
        }
    }

    /** komisiLama null = pendaftaran / pergantian (name tag dilampirkan); terisi = perubahan komisi. */
    private void kirimPendaftaran(long id, String komisiLama) {
        List<Map<String, Object>> l = jdbc.queryForList(SELECT_KARTU + " where p.id = ?", id);
        if (!l.isEmpty()) {
            Map<String, Object> r = l.getFirst();
            notifikasi.utusan(penerima(r), komisiLama, komisiLama != null ? null : NameTagMuktamar13Pdf.buat(List.of(kartu(r))));
        }
    }

    private void kirimUlangNameTag(long id) {
        try {
            List<Map<String, Object>> l = jdbc.queryForList(SELECT_KARTU + " where p.id = ?", id);
            if (l.isEmpty() || kosong(l.getFirst().get("email")) || kosong(l.getFirst().get("kode_tiket"))) {
                return;
            }
            Map<String, Object> r = l.getFirst();
            if (notifikasi.nameTag(penerima(r), NameTagMuktamar13Pdf.buat(List.of(kartu(r))))) {
                jdbc.update("update " + PESERTA + " set nametag_terkirim_at = now() where id = ?", id);
            }
        } catch (Exception e) {
            log.error("Kirim ulang name tag Muktamar XIII id {} gagal: {}", id, e.getMessage());
        }
    }

    private void ingatkanFoto(long id) {
        try {
            List<Map<String, Object>> l = jdbc.queryForList(SELECT_KARTU + " where p.id = ? and (p.pengingat_foto_at is null "
                    + "or p.pengingat_foto_at < now() - interval 1 day)", id);
            if (l.isEmpty() || kosong(l.getFirst().get("email"))) {
                return;
            }
            Map<String, Object> r = l.getFirst();
            int[] ukuran = null;
            String kunci = kunciFoto(teks(r.get("foto_anggota")));
            if (kunci != null) {
                byte[] isi = foto(teks(r.get("foto_anggota")));
                // Foto ada tetapi gagal dibaca dari S3: jangan menuduh fotonya kecil.
                if (isi == null || (ukuran = NameTagMuktamar13Pdf.fotoTerlaluKecil(isi)) == null) {
                    return;
                }
            }
            if (notifikasi.pengingatFoto(penerima(r), ukuran)) {
                jdbc.update("update " + PESERTA + " set pengingat_foto_at = now() where id = ?", id);
            }
        } catch (Exception e) {
            log.error("Pengingat foto Muktamar XIII id {} gagal: {}", id, e.getMessage());
        }
    }

    private NotifikasiMuktamar13.Utusan penerima(Map<String, Object> r) {
        String st = teks(r.get("status"));
        return new NotifikasiMuktamar13.Utusan(teks(r.get("kode_tiket")), teks(r.get("nama_lengkap")), teks(r.get("npa")), labelStatus(st),
                labelKomisi(teks(r.get("komisi"))), labelUtusan(teks(r.get("utusan")), teks(r.get("nama_pw")), teks(r.get("nama_pd")), teks(r.get("nama_pc"))),
                teks(r.get("nama_pc")), teks(r.get("nama_pd")), teks(r.get("nama_pw")), teks(r.get("no_hp")), teks(r.get("email")));
    }

    // ------------------------------------------------------------------ cakupan wilayah

    /** level null = semua anggota; lhkSaja = pengurus LHK (semua anggota, utusan LHK saja). */
    record Cakupan(String level, String kd, String nama, boolean lhkSaja) {
        String where(List<Object> args) {
            if (level == null) {
                return "";
            }
            args.add(kd);
            return " and a." + level + " = ?";
        }
    }

    Cakupan cakupan(Jwt jwt, String status) {
        if (!Akses.boleh(jwt, "muktamar13.create")) {
            return null;
        }
        List<String> roles = jwt.getClaimAsStringList("roles");
        Set<String> r = roles == null ? Set.of() : Set.copyOf(roles);
        if (r.contains("superadmin") || r.contains("admin_pp") || r.contains("tasykil_pp")) {
            return new Cakupan(null, null, null, false);
        }
        if (r.contains("tasykil_lhk")) {
            return PESERTA_.equals(status) ? new Cakupan(null, null, null, true) : null;
        }
        String level = r.contains("admin_pw") || r.contains("tasykil_pw") ? "pw"
                : r.contains("admin_pd") || r.contains("tasykil_pd") ? "pd"
                : r.contains("admin_pc") || r.contains("tasykil_pc") ? "pc" : null;
        Map<String, Object> admin = anggotaLogin(jwt);
        if (level == null || admin == null || kosong(admin.get(level))) {
            return null;
        }
        return new Cakupan(level, teks(admin.get(level)), teks(admin.get("nama_" + level)), false);
    }

    static List<String> utusanTersedia(Cakupan c, String status) {
        if (c == null) {
            return List.of();
        }
        List<String> lhk = PESERTA_.equals(status) ? List.of(LHK) : List.of();
        if (c.lhkSaja()) {
            return lhk;
        }
        if (c.level() == null) {
            List<String> l = new ArrayList<>(TINGKAT);
            l.addAll(lhk);
            return l;
        }
        return switch (c.level()) {
            case "pw" -> TINGKAT;
            case "pd" -> List.of("PD", "PC");
            default -> List.of("PC");
        };
    }

    private static String labelCakupan(Cakupan c, Jwt jwt) {
        if (c == null) {
            return null;
        }
        if (c.level() == null) {
            return c.lhkSaja() ? "Semua anggota (utusan " + LHK + ")" : "Semua anggota";
        }
        return c.level().toUpperCase(Locale.ROOT) + " " + (c.nama() == null || c.nama().isBlank() ? c.kd() : c.nama());
    }

    private List<PesertaMuktamar13Dto.PilihanUtusan> pilihanUtusan(Map<String, Object> a, String status, List<String> tersedia) {
        List<PesertaMuktamar13Dto.PilihanUtusan> l = new ArrayList<>();
        for (String t : TINGKAT) {
            String lv = t.toLowerCase(Locale.ROOT);
            if (kosong(a.get(lv)) || kosong(a.get("nama_" + lv))) {
                continue;
            }
            var r = kuota.ringkasan(status, t, teks(a.get(lv)));
            l.add(new PesertaMuktamar13Dto.PilihanUtusan(t, teks(a.get("nama_" + lv)), r.kuota(), r.terpakai(), r.sisa()));
        }
        if (tersedia.contains(LHK)) {
            var r = kuota.ringkasan(status, LHK, LHK);
            l.add(new PesertaMuktamar13Dto.PilihanUtusan(LHK, NAMA_LHK, r.kuota(), r.terpakai(), r.sisa()));
        }
        return l;
    }

    // ------------------------------------------------------------------ bantuan

    private static final String SELECT_ANGGOTA = "select a.id_anggota, a.npa, a.nama_lengkap, a.no_telpon, a.email, a.status_aktif, a.foto, a.pw, a.pd, "
            + "a.pc, pw.nama_pw, pd.nama_pd, pc.nama_pc from t_anggota a left join t_pw pw on pw.kd_pw = a.pw left join t_pd pd on pd.kd_pd = a.pd "
            + "left join t_pc pc on pc.kd_pc = a.pc";
    private static final String SELECT_KARTU = "select p.*, a.foto as foto_anggota from " + PESERTA + " p left join t_anggota a on a.id_anggota = p.id_anggota";
    private static final String SELECT = "select p.*, a.foto as foto_anggota, (select g.nama_lama from " + PERGANTIAN + " g where g.peserta_id = p.id "
            + "order by g.id desc limit 1) as menggantikan from " + PESERTA + " p left join t_anggota a on a.id_anggota = p.id_anggota";

    private Map<String, Object> anggotaLogin(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) {
            return null;
        }
        List<Map<String, Object>> l = jdbc.queryForList(SELECT_ANGGOTA + " where a.npa = ? and a.deleted_at is null", jwt.getSubject());
        return l.isEmpty() ? null : l.getFirst();
    }

    private Map<String, Object> baris(long id) {
        List<Map<String, Object>> l = jdbc.queryForList(SELECT_KARTU + " where p.id = ?", id);
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Data tidak ditemukan.");
        }
        return l.getFirst();
    }

    private List<Long> beremail(Filter f) {
        String where = (f.where().isEmpty() ? " where " : f.where() + " and ") + "p.email is not null and p.email <> ''";
        return jdbc.queryForList("select p.id from " + PESERTA + " p" + where + " order by p.id", Long.class, f.args());
    }

    private NameTagMuktamar13Pdf.Kartu kartu(Map<String, Object> r) {
        String kode = teks(r.get("kode_tiket"));
        String st = teks(r.get("status"));
        return new NameTagMuktamar13Pdf.Kartu(PENINJAU_.equals(st) ? NameTagMuktamar13Pdf.Jenis.PENINJAU : NameTagMuktamar13Pdf.Jenis.PESERTA, kode,
                teks(r.get("nama_lengkap")), teks(r.get("npa")), labelUtusan(teks(r.get("utusan")), teks(r.get("nama_pw")), teks(r.get("nama_pd")),
                teks(r.get("nama_pc"))), foto(teks(r.get("foto_anggota"))), tiket.urlCheckin(kode));
    }

    static String kunciFoto(String fotoAnggota) {
        return fotoAnggota != null && !fotoAnggota.isBlank() && !"-".equals(fotoAnggota) && !"default.png".equals(fotoAnggota)
                ? "images/anggota/" + fotoAnggota : null;
    }

    private byte[] foto(String fotoAnggota) {
        String kunci = kunciFoto(fotoAnggota);
        if (kunci == null) {
            return null;
        }
        try {
            return storage.downloadFile(kunci);
        } catch (Exception e) {
            log.info("Foto name tag {} tidak dapat diambil: {}", kunci, e.getMessage());
            return null;
        }
    }

    private static boolean kosong(Object o) {
        return o == null || o.toString().isBlank();
    }

    private record Filter(String where, Object[] args, String status, String komisi) {
        String label() {
            return status == null ? "peserta & peninjau" : labelStatus(status).toLowerCase(Locale.ROOT);
        }
    }

    /** status: peserta / peninjau / semua (kosong = peserta, seperti menu Peserta aplikasi lama); komisi: A/B/C. */
    private static Filter filter(String status, String komisi) {
        String s = status == null || status.isBlank() ? PESERTA_ : status.strip().toLowerCase(Locale.ROOT);
        String st = PESERTA_.equals(s) || PENINJAU_.equals(s) ? s : null;
        String k = komisi == null ? "" : komisi.strip().toUpperCase(Locale.ROOT);
        String km = KOMISI.containsKey(k) ? k : null;
        List<String> syarat = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (st != null) {
            syarat.add("p.status = ?");
            args.add(st);
        }
        if (km != null) {
            syarat.add("p.komisi = ?");
            args.add(km);
        }
        return new Filter(syarat.isEmpty() ? "" : " where " + String.join(" and ", syarat), args.toArray(), st, km);
    }

    private static PesertaMuktamar13Dto.Utusan utusan(ResultSet rs) throws SQLException {
        String st = rs.getString("status");
        return new PesertaMuktamar13Dto.Utusan(rs.getLong("id"), rs.getString("kode_tiket"), st, labelStatus(st), rs.getString("komisi"),
                labelKomisi(rs.getString("komisi")), rs.getString("utusan"), labelUtusan(rs.getString("utusan"), rs.getString("nama_pw"),
                rs.getString("nama_pd"), rs.getString("nama_pc")), rs.getString("npa"), rs.getString("nama_lengkap"), rs.getString("no_hp"),
                rs.getString("email"), rs.getString("nama_pc"), rs.getString("nama_pd"), rs.getString("nama_pw"), rs.getString("didaftarkan_oleh"),
                rs.getString("menggantikan"), kunciFoto(rs.getString("foto_anggota")) != null, iso(rs.getTimestamp("nametag_terkirim_at")),
                iso(rs.getTimestamp("pengingat_foto_at")), iso(rs.getTimestamp("checked_in_at")), iso(rs.getTimestamp("created_at")));
    }
}

package id.or.persis.pemudi.annisaservice.service.acara;

import id.or.persis.pemudi.annisaservice.dto.acara.AcaraPublikDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.pkp.PendaftaranPkpService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.05
 */

/**
 * Formulir publik seminar & talkshow (port SeminarController/TalkshowController + KuotaPeserta). Kursi utama dipakai
 * peserta terdaftar & menunggu bayar yang belum lewat tenggat; daftar cadangan hanya dibuka saat kursi utama penuh.
 * Waktu ditulis & dibandingkan dengan now() MySQL agar konsisten dengan kolom timestamp.
 */
@Slf4j
@Service
@Transactional
public class AcaraService {

    public static final String TERDAFTAR = "terdaftar";
    public static final String CADANGAN = "cadangan";
    public static final String MENUNGGU_BAYAR = "menunggu_bayar";
    public static final String KEDALUWARSA = "kedaluwarsa";

    static final String KARAKTER = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    static final Set<String> STATUS_ANGGOTA = Set.of("anggota", "simpatisan", "otonom", "umum");
    static final Set<String> EKS_BUKTI = Set.of("jpg", "jpeg", "png", "webp", "bmp");
    static final int MAKS_BUKTI = 5000 * 1024;
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern HP = Pattern.compile("^\\+?[0-9]{9,15}$");
    private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");
    private static final DateTimeFormatter FORMAT_WIB = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy 'pukul' HH.mm", Locale.forLanguageTag("id"));
    private static final String KOLOM = "id, registration_id, status_pendaftaran, status_anggota, npa, nama_lengkap, no_hp, email, nama_pc, "
            + "infaq_amount, checked_in_at, dinaikkan_at, token_bayar";

    /** Berkas yang diunggah: nama asli & isi. */
    public record Berkas(String nama, byte[] isi) {
    }

    record Kuota(int kuota, int terisi, int kuotaCadangan, int terisiCadangan) {
        int sisa() {
            return Math.max(0, kuota - terisi);
        }

        int sisaCadangan() {
            return Math.max(0, kuotaCadangan - terisiCadangan);
        }

        boolean penuh() {
            return sisa() == 0;
        }

        boolean cadanganDibuka() {
            return penuh() && sisaCadangan() > 0;
        }
    }

    private final JdbcTemplate jdbc;
    private final StorageService storage;
    private final PenjagaPublik penjaga;
    private final AcaraProperties props;
    private final NotifikasiAcara notifikasi;
    private final TandaTiket tanda;
    private final SecureRandom acak = new SecureRandom();

    public AcaraService(JdbcTemplate jdbc, StorageService storage, PenjagaPublik penjaga, AcaraProperties props,
                        NotifikasiAcara notifikasi, TandaTiket tanda) {
        this.jdbc = jdbc;
        this.storage = storage;
        this.penjaga = penjaga;
        this.props = props;
        this.notifikasi = notifikasi;
        this.tanda = tanda;
    }

    // ------------------------------------------------------------------ info & kuota

    @Transactional(readOnly = true)
    public AcaraPublikDto.Info info(JenisAcara j, String ip) {
        penjaga.periksaCek(ip);
        AcaraProperties.Info i = props.info(j);
        Kuota k = kuota(j);
        return new AcaraPublikDto.Info(j.slug, i.getNama(), i.getJudul(), i.getTema(), i.getPengisi(), i.getWaktu(), i.getTempat(),
                k.kuota(), k.terisi(), k.sisa(), k.kuotaCadangan(), k.sisaCadangan(), k.penuh(), k.cadanganDibuka(), jam(j));
    }

    Kuota kuota(JenisAcara j) {
        AcaraProperties.Info i = props.info(j);
        Integer terisi = jdbc.queryForObject("select count(*) from " + j.tabel + " where status_pendaftaran = 'terdaftar' "
                + "or (status_pendaftaran = 'menunggu_bayar' and dinaikkan_at >= now() - interval ? hour)", Integer.class, jam(j));
        Integer cadangan = jdbc.queryForObject("select count(*) from " + j.tabel + " where status_pendaftaran = 'cadangan'", Integer.class);
        return new Kuota(Math.max(0, i.getKuota()), terisi == null ? 0 : terisi, Math.max(0, i.getKuotaCadangan()), cadangan == null ? 0 : cadangan);
    }

    @Transactional(readOnly = true)
    public AcaraPublikDto.Anggota cekAnggota(JenisAcara j, String npa, String ip) {
        penjaga.periksaCek(ip);
        Map<String, Object> a = anggota(bersih(npa));
        return new AcaraPublikDto.Anggota(teks(a.get("npa")), teks(a.get("nama_lengkap")), teks(a.get("nama_pc")));
    }

    private Map<String, Object> anggota(String npa) {
        List<Map<String, Object>> l = jdbc.queryForList("select a.npa, a.nama_lengkap, a.no_telpon, a.email, pc.nama_pc "
                + "from t_anggota a left join t_pc pc on pc.kd_pc = a.pc where a.npa = ? and a.deleted_at is null", npa);
        if (npa.isEmpty() || l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "NPA_TIDAK_ADA", "NPA tidak ditemukan. Mohon periksa kembali NPA yang dimasukkan.");
        }
        return l.getFirst();
    }

    // ------------------------------------------------------------------ daftar

    public AcaraPublikDto.Hasil daftar(JenisAcara j, AcaraPublikDto.Daftar req, Berkas bukti, String ip) {
        if (req == null) {
            throw salah("Data pendaftaran kosong.");
        }
        penjaga.periksaKirim(ip, req.captcha(), req.situs());
        boolean cadangan = "cadangan".equals(bersih(req.jalur()));
        String status = bersih(req.statusAnggota()).toLowerCase(Locale.ROOT);
        List<String> galat = new ArrayList<>();
        if (!STATUS_ANGGOTA.contains(status)) {
            galat.add("Pilih status keanggotaan.");
        }
        if (!cadangan) {
            periksaBayar(req.infaq(), bukti, galat);
        }
        String nama = bersih(req.namaLengkap());
        String hp = bersih(req.noHp()).replaceAll("[\\s-]", "");
        String email = bersih(req.email());
        if ("anggota".equals(status)) {
            if (bersih(req.npa()).isEmpty()) {
                galat.add("NPA wajib diisi.");
            }
        } else if (STATUS_ANGGOTA.contains(status)) {
            if (nama.isEmpty() || nama.length() > 255) {
                galat.add("Nama lengkap wajib diisi.");
            }
            if (!HP.matcher(hp).matches()) {
                galat.add("Nomor WhatsApp tidak valid.");
            }
            if (!EMAIL.matcher(email).matches() || email.length() > 100) {
                galat.add("Email tidak valid.");
            }
            if (!"L".equals(req.jenisKelamin()) && !"P".equals(req.jenisKelamin())) {
                galat.add("Pilih jenis kelamin.");
            }
            if (req.usia() == null || req.usia() < 1 || req.usia() > 120) {
                galat.add("Usia harus 1–120 tahun.");
            }
        }
        if (!galat.isEmpty()) {
            throw salah("Data belum valid: " + String.join(" ", galat));
        }

        String npa = null;
        String pc = null;
        String jk = req.jenisKelamin();
        Integer usia = req.usia();
        if ("anggota".equals(status)) {
            Map<String, Object> a = anggota(bersih(req.npa()));
            npa = teks(a.get("npa"));
            nama = teks(a.get("nama_lengkap"));
            hp = teks(a.get("no_telpon"));
            email = teks(a.get("email"));
            pc = teks(a.get("nama_pc"));
            jk = null;
            usia = null;
        }
        // Cek awal sebelum mengunggah bukti; penegakan sebenarnya ada di bagian terkunci.
        Kuota k = kuota(j);
        if (cadangan ? !k.cadanganDibuka() : k.penuh()) {
            throw kuotaBerubah(k);
        }

        String noReg = nomorBaru(j);
        String kunciBukti = cadangan ? null : unggahBukti(j, noReg, bukti);
        Object[] nilai = {noReg, cadangan ? CADANGAN : TERDAFTAR, status, npa, nama, kosongJadiNull(hp), kosongJadiNull(email), jk, usia, pc,
                cadangan ? null : req.infaq(), kunciBukti};
        Long id;
        try {
            id = terkunci(j, () -> {
                Kuota kk = kuota(j);
                if (cadangan ? !kk.cadanganDibuka() : kk.penuh()) {
                    return null;
                }
                jdbc.update("insert into " + j.tabel + " (registration_id, status_pendaftaran, status_anggota, npa, nama_lengkap, no_hp, email, "
                        + "jenis_kelamin, usia, nama_pc, infaq_amount, bukti_transfer_url, created_at, updated_at) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now(), now())", nilai);
                return jdbc.queryForObject("select last_insert_id()", Long.class);
            });
        } catch (RuntimeException e) {
            hapusAman(kunciBukti);
            throw e;
        }
        if (id == null) {
            hapusAman(kunciBukti);
            throw kuotaBerubah(kuota(j));
        }
        setelahRollback(() -> hapusAman(kunciBukti));
        Peserta p = peserta(j, "id = ?", id);
        log.info("Pendaftaran {} {} ({}, {})", j.slug, noReg, p.status(), ip);
        if (cadangan) {
            int antrean = nomorAntrean(j, id);
            setelahCommit(() -> notifikasi.cadangan(j, p, antrean));
            return new AcaraPublikDto.Hasil(noReg, nama, CADANGAN, antrean, null, "Anda terdaftar sebagai cadangan dengan nomor registrasi "
                    + noReg + " (antrean ke-" + antrean + "). Kami akan menghubungi Anda melalui Email & WhatsApp bila ada kursi kosong.");
        }
        setelahCommit(() -> notifikasi.eTiket(j, p));
        return new AcaraPublikDto.Hasil(noReg, nama, TERDAFTAR, null, tanda.buat(j, noReg),
                "Data berhasil dikirim. E-tiket dengan nomor registrasi " + noReg + " telah dikirimkan melalui Email & WhatsApp.");
    }

    int nomorAntrean(JenisAcara j, long id) {
        Integer n = jdbc.queryForObject("select count(*) from " + j.tabel + " where status_pendaftaran = 'cadangan' and id <= ?", Integer.class, id);
        return n == null ? 0 : n;
    }

    // ------------------------------------------------------------------ bayar (cadangan yang dinaikkan)

    @Transactional(readOnly = true)
    public AcaraPublikDto.Bayar infoBayar(JenisAcara j, String token, String ip) {
        penjaga.periksaCek(ip);
        Peserta p = denganToken(j, token);
        return new AcaraPublikDto.Bayar(p.registrationId(), p.nama(), p.status(), formatWib(batasBayar(j, p)), lewatTenggat(j, p),
                TERDAFTAR.equals(p.status()) ? tanda.buat(j, p.registrationId()) : null);
    }

    public AcaraPublikDto.Hasil bayar(JenisAcara j, String token, Integer infaq, Berkas bukti, String captcha, String situs, String ip) {
        penjaga.periksaKirim(ip, captcha, situs);
        Peserta p = denganToken(j, token);
        if (!MENUNGGU_BAYAR.equals(p.status()) && !KEDALUWARSA.equals(p.status())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "LINK_TIDAK_BERLAKU", "Link pembayaran tidak berlaku atau sudah digunakan.");
        }
        if (lewatTenggat(j, p)) {
            throw lewat(j, p);
        }
        List<String> galat = new ArrayList<>();
        periksaBayar(infaq, bukti, galat);
        if (!galat.isEmpty()) {
            throw salah("Data belum valid: " + String.join(" ", galat));
        }
        String kunci = unggahBukti(j, p.registrationId(), bukti);
        // Bersyarat pada status & tenggat: klik ganda tidak mengirim e-tiket dua kali, bukti setelah tenggat tidak mengambil kursi.
        int n = jdbc.update("update " + j.tabel + " set status_pendaftaran = 'terdaftar', infaq_amount = ?, bukti_transfer_url = ?, updated_at = now() "
                + "where id = ? and status_pendaftaran = 'menunggu_bayar' and dinaikkan_at >= now() - interval ? hour", infaq, kunci, p.id(), jam(j));
        if (n == 0) {
            Peserta kini = peserta(j, "id = ?", p.id());
            if (lewatTenggat(j, kini)) {
                hapusAman(kunci);
                throw lewat(j, kini);
            }
            // Klik ganda: berkasnya sama dengan milik kiriman pertama, jangan dihapus.
            throw new BusinessException(HttpStatus.CONFLICT, "SUDAH_DIBAYAR", "Pembayaran ini sudah diproses. E-tiket telah dikirim.");
        }
        Peserta lunas = peserta(j, "id = ?", p.id());
        setelahCommit(() -> notifikasi.eTiket(j, lunas));
        return new AcaraPublikDto.Hasil(p.registrationId(), p.nama(), TERDAFTAR, null, tanda.buat(j, p.registrationId()),
                "Terima kasih. E-tiket dengan nomor registrasi " + p.registrationId() + " telah dikirimkan melalui Email & WhatsApp.");
    }

    // ------------------------------------------------------------------ e-tiket & check-in

    @Transactional(readOnly = true)
    public AcaraPublikDto.Tiket tiket(JenisAcara j, String noReg, String t, String ip) {
        penjaga.periksaCek(ip);
        Peserta p = bertanda(j, noReg, t);
        return new AcaraPublikDto.Tiket(p.registrationId(), p.nama(), Peserta.labelStatusAnggota(p.statusAnggota()), p.npa(), p.namaPc(),
                p.status(), formatWib(p.checkedInAt()), tanda.buat(j, p.registrationId()));
    }

    @Transactional(readOnly = true)
    public byte[] tiketPdf(JenisAcara j, String noReg, String t, String ip) {
        penjaga.periksaCek(ip);
        Peserta p = bertanda(j, noReg, t);
        if (!TERDAFTAR.equals(p.status())) {
            throw new BusinessException(HttpStatus.CONFLICT, "BELUM_TERDAFTAR", "E-tiket belum tersedia: status pendaftaran "
                    + Peserta.labelPendaftaran(p.status()).toLowerCase(Locale.ROOT) + ".");
        }
        return ETiketPdf.buat(props.info(j), p, notifikasi.urlCheckin(j, p.registrationId()));
    }

    public AcaraPublikDto.Checkin checkin(JenisAcara j, String noReg, String t, String ip) {
        penjaga.periksaCek(ip);
        Peserta p = bertanda(j, noReg, t);
        // Cadangan & yang belum membayar belum memegang e-tiket.
        if (!TERDAFTAR.equals(p.status())) {
            throw new BusinessException(HttpStatus.CONFLICT, "BELUM_TERDAFTAR", "Check-in ditolak: status pendaftaran "
                    + p.registrationId() + " adalah " + Peserta.labelPendaftaran(p.status()).toLowerCase(Locale.ROOT) + ".");
        }
        boolean sudah = p.checkedInAt() != null;
        if (!sudah) {
            jdbc.update("update " + j.tabel + " set checked_in_at = now(), updated_at = now() where id = ? and checked_in_at is null", p.id());
            p = peserta(j, "id = ?", p.id());
        }
        return new AcaraPublikDto.Checkin(p.registrationId(), p.nama(), Peserta.labelStatusAnggota(p.statusAnggota()), p.npa(), p.namaPc(),
                sudah, formatWib(p.checkedInAt()));
    }

    // ------------------------------------------------------------------ bantuan

    private Peserta bertanda(JenisAcara j, String noReg, String t) {
        String kode = bersih(noReg).toUpperCase(Locale.ROOT);
        List<Peserta> l = kode.length() == 4 && tanda.sah(j, kode, t)
                ? jdbc.query("select " + KOLOM + " from " + j.tabel + " where registration_id = ?", PETA, kode) : List.of();
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIKET_TIDAK_ADA", "Tiket dengan nomor registrasi " + kode + " tidak ditemukan.");
        }
        return l.getFirst();
    }

    private Peserta denganToken(JenisAcara j, String token) {
        String t = bersih(token);
        List<Peserta> l = t.length() < 20 ? List.of()
                : jdbc.query("select " + KOLOM + " from " + j.tabel + " where token_bayar = ?", PETA, t);
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "LINK_TIDAK_BERLAKU", "Link pembayaran tidak berlaku atau sudah digunakan.");
        }
        return l.getFirst();
    }

    Peserta peserta(JenisAcara j, String syarat, Object nilai) {
        return jdbc.queryForObject("select " + KOLOM + " from " + j.tabel + " where " + syarat, PETA, nilai);
    }

    static final RowMapper<Peserta> PETA = (rs, i) -> new Peserta(rs.getLong("id"), rs.getString("registration_id"),
            rs.getString("status_pendaftaran"), rs.getString("status_anggota"), rs.getString("npa"), rs.getString("nama_lengkap"),
            rs.getString("no_hp"), rs.getString("email"), rs.getString("nama_pc"), (Integer) rs.getObject("infaq_amount", Integer.class),
            instan(rs.getTimestamp("checked_in_at")), instan(rs.getTimestamp("dinaikkan_at")), rs.getString("token_bayar"));

    private static Instant instan(Timestamp t) {
        return t == null ? null : t.toInstant();
    }

    int jam(JenisAcara j) {
        return Math.max(1, props.info(j).getBatasBayarJam());
    }

    Instant batasBayar(JenisAcara j, Peserta p) {
        return p.dinaikkanAt() == null ? null : p.dinaikkanAt().plus(jam(j), ChronoUnit.HOURS);
    }

    /** Sudah ditandai kedaluwarsa, atau masih menunggu bayar tapi lewat tenggat. */
    boolean lewatTenggat(JenisAcara j, Peserta p) {
        if (KEDALUWARSA.equals(p.status())) {
            return true;
        }
        Instant batas = batasBayar(j, p);
        return MENUNGGU_BAYAR.equals(p.status()) && batas != null && batas.isBefore(Instant.now());
    }

    /** Contoh: "Selasa, 29 September 2026 pukul 14.00 WIB". */
    public static String formatWib(Instant t) {
        return t == null ? null : FORMAT_WIB.format(t.atZone(WIB)) + " WIB";
    }

    private BusinessException lewat(JenisAcara j, Peserta p) {
        return new BusinessException(HttpStatus.GONE, "LEWAT_TENGGAT", "Mohon maaf, batas waktu pembayaran telah berakhir pada "
                + formatWib(batasBayar(j, p)) + ". Kursi dialihkan ke peserta cadangan berikutnya.");
    }

    private static BusinessException kuotaBerubah(Kuota k) {
        String m;
        if (!k.penuh()) {
            m = "Kursi peserta tersedia kembali. Silakan muat ulang halaman dan daftar sebagai peserta.";
        } else if (k.cadanganDibuka()) {
            m = "Mohon maaf, kuota " + k.kuota() + " peserta sudah terpenuhi. Anda masih bisa mendaftar sebagai cadangan tanpa membayar terlebih dahulu.";
        } else {
            m = "Mohon maaf, kuota peserta dan daftar cadangan sudah terpenuhi. Pendaftaran ditutup.";
        }
        return new BusinessException(HttpStatus.CONFLICT, "KUOTA_BERUBAH", m);
    }

    private static void periksaBayar(Integer infaq, Berkas bukti, List<String> galat) {
        if (infaq == null || infaq < 1000) {
            galat.add("Infaq minimal Rp1.000.");
        }
        if (bukti == null || bukti.isi() == null || bukti.isi().length == 0) {
            galat.add("Bukti transfer wajib diunggah.");
        } else if (!EKS_BUKTI.contains(PendaftaranPkpService.ekstensi(bukti.nama()))) {
            galat.add("Bukti transfer harus berupa JPG, PNG, WEBP, atau BMP.");
        } else if (bukti.isi().length > MAKS_BUKTI) {
            galat.add("Bukti transfer maksimal 5 MB.");
        }
    }

    private String unggahBukti(JenisAcara j, String noReg, Berkas b) {
        String eks = PendaftaranPkpService.ekstensi(b.nama());
        String kunci = j.slug + "/bukti-transfer/" + noReg + "." + eks;
        try {
            BerkasS3.simpan(storage, kunci, b.isi(), BerkasS3.tipeKonten(kunci));
        } catch (RuntimeException e) {
            log.error("Bukti transfer {} gagal diunggah: {}", kunci, e.getMessage());
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "UNGGAH_GAGAL", "Bukti transfer gagal diunggah. Mohon coba lagi.");
        }
        return kunci;
    }

    private String nomorBaru(JenisAcara j) {
        for (int n = 0; n < 50; n++) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                sb.append(KARAKTER.charAt(acak.nextInt(KARAKTER.length())));
            }
            Integer ada = jdbc.queryForObject("select count(*) from " + j.tabel + " where registration_id = ?", Integer.class, sb.toString());
            if (ada == null || ada == 0) {
                return sb.toString();
            }
        }
        throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "SERVER_RAMAI", "Server sedang ramai. Mohon coba lagi.");
    }

    /**
     * Cek kuota & insert dikunci bersama (GET_LOCK) supaya submit berbarengan di kursi terakhir tidak melewati kuota.
     * Kunci dilepas setelah transaksi selesai (di koneksi yang sama) agar baris baru sudah terlihat oleh pemegang berikutnya.
     */
    <T> T terkunci(JenisAcara j, Supplier<T> kerja) {
        String nama = "kuota_" + j.slug;
        Integer dapat = jdbc.queryForObject("select get_lock(?, 10)", Integer.class, nama);
        if (dapat == null || dapat != 1) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "SERVER_RAMAI", "Server sedang ramai. Mohon coba kirim ulang beberapa saat lagi.");
        }
        Runnable lepas = () -> {
            try {
                jdbc.queryForObject("select release_lock(?)", Integer.class, nama);
            } catch (Exception e) {
                log.warn("Kunci {} gagal dilepas: {}", nama, e.getMessage());
            }
        };
        boolean sinkron = TransactionSynchronizationManager.isSynchronizationActive();
        if (sinkron) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    lepas.run();
                }
            });
        }
        try {
            return kerja.get();
        } finally {
            if (!sinkron) {
                lepas.run();
            }
        }
    }

    private void hapusAman(String kunci) {
        if (kunci == null) {
            return;
        }
        try {
            BerkasS3.hapus(storage, kunci);
        } catch (Exception e) {
            log.warn("Berkas {} gagal dibersihkan: {}", kunci, e.getMessage());
        }
    }

    private static String bersih(String s) {
        return s == null ? "" : s.trim();
    }

    private static String teks(Object o) {
        return o == null ? null : o.toString();
    }

    private static String kosongJadiNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static BusinessException salah(String pesan) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "DATA_TIDAK_VALID", pesan);
    }

    private static void setelahCommit(Runnable r) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    r.run();
                }
            });
        } else {
            r.run();
        }
    }

    private static void setelahRollback(Runnable r) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        r.run();
                    }
                }
            });
        }
    }
}

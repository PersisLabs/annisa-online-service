package id.or.persis.pemudi.annisaservice.service.pkp;

import id.or.persis.pemudi.annisaservice.dto.publik.CekAnggotaDto;
import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranHasilDto;
import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranPkpRequest;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.ajuan.AjuanService;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 06.11
 */

/**
 * Formulir publik pendaftaran PKP (t_pkp1) & TAM (t_pkp2 + t_pkp2_file). Hanya anggota aktif; pendaftaran ganda
 * ditolak selama masih diproses atau bila sudah lulus.
 */
@Slf4j
@Service
@Transactional
public class PendaftaranPkpService {

    static final int MAKS_BERKAS = 5 * 1024 * 1024;
    static final Set<String> EKS_REKOMENDASI = Set.of("pdf", "doc", "docx");
    static final Set<String> EKS_BUKTI = Set.of("jpg", "jpeg", "png", "webp");
    private static final Pattern NPA = Pattern.compile("^\\d{2}\\.\\d{4}$");
    private static final DateTimeFormatter STEMPEL = DateTimeFormatter.ofPattern("ddMMyyyy_HHmmss");

    /** Berkas TAM yang diunggah: nama asli & isi. */
    public record Berkas(String nama, byte[] isi) {
    }

    private final JdbcTemplate jdbc;
    private final StorageService storage;
    private final PenjagaPublik penjaga;
    private final MailService mailService;
    private final WhatsAppService whatsAppService;

    public PendaftaranPkpService(JdbcTemplate jdbc, StorageService storage, PenjagaPublik penjaga, MailService mailService,
                                 WhatsAppService whatsAppService) {
        this.jdbc = jdbc;
        this.storage = storage;
        this.penjaga = penjaga;
        this.mailService = mailService;
        this.whatsAppService = whatsAppService;
    }

    @Transactional(readOnly = true)
    public CekAnggotaDto cekAnggota(String npa, String ip) {
        penjaga.periksaCek(ip);
        Map<String, Object> a = anggotaAktif(npa);
        return new CekAnggotaDto(teks(a.get("npa")), teks(a.get("nama_lengkap")), teks(a.get("nama_pc")),
                samarkan(teks(a.get("no_telpon"))));
    }

    public PendaftaranHasilDto daftar(JenisPkp j, PendaftaranPkpRequest req, Berkas rekomendasi, Berkas bukti, String ip) {
        if (req == null) {
            throw salah("DATA_TIDAK_VALID", "Data pendaftaran kosong.");
        }
        penjaga.periksaKirim(ip, req.captcha(), req.situs());
        List<String> galat = new ArrayList<>();
        String lokasi = bersih(req.lokasi());
        if (lokasi.isEmpty() || lokasi.length() > 50) {
            galat.add("Lokasi wajib diisi (maks. 50 karakter).");
        }
        LocalDate mulai = tanggal(req.tanggal());
        LocalDate selesai = j.tam ? tanggal(req.tanggalSelesai()) : null;
        if (mulai == null) {
            galat.add(j.tam ? "Tanggal mulai tidak valid." : "Tanggal PKP tidak valid.");
        }
        if (j.tam && selesai == null) {
            galat.add("Tanggal selesai tidak valid.");
        } else if (j.tam && mulai != null && selesai.isBefore(mulai)) {
            galat.add("Tanggal selesai tidak boleh sebelum tanggal mulai.");
        }
        if (j.tam) {
            periksaBerkas(rekomendasi, EKS_REKOMENDASI, "Surat rekomendasi", "PDF atau Word", galat);
            periksaBerkas(bukti, EKS_BUKTI, "Bukti transfer", "JPG, PNG, atau WEBP", galat);
        }
        if (!galat.isEmpty()) {
            throw salah("DATA_TIDAK_VALID", "Data belum valid: " + String.join(" ", galat));
        }
        Map<String, Object> a = anggotaAktif(req.npa());
        String npa = teks(a.get("npa"));
        tolakGanda(j, npa);

        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        if (j.tam) {
            jdbc.update("insert into t_pkp2 (npa, lokasi, tanggal_pkp, tanggal_pkp_end, status, created_at, updated_at) "
                    + "values (?, ?, ?, ?, 'INIT', ?, ?)", npa, lokasi, mulai.toString(), selesai.toString(), now, now);
        } else {
            jdbc.update("insert into t_pkp1 (npa, lokasi, tanggal_pkp, status, created_at, updated_at) values (?, ?, ?, 'INIT', ?, ?)",
                    npa, lokasi, mulai.toString(), now, now);
        }
        long id = jdbc.queryForObject("select last_insert_id()", Long.class);
        if (j.tam) {
            List<String> tersimpan = new ArrayList<>();
            try {
                simpanBerkas(id, rekomendasi, now, tersimpan);
                simpanBerkas(id, bukti, now, tersimpan);
            } catch (RuntimeException e) {
                tersimpan.forEach(this::hapusAman);
                throw e;
            }
            setelahRollback(() -> tersimpan.forEach(this::hapusAman));
        }
        String nama = teks(a.get("nama_lengkap"));
        String email = teks(a.get("email"));
        String telp = teks(a.get("no_telpon"));
        String kegiatan = j.tam ? "TAM" : "PKP";
        log.info("Pendaftaran {} {} untuk {} lewat formulir publik ({})", kegiatan, id, npa, ip);
        setelahCommit(() -> {
            kirimWa(telp, pesanWa(j, nama, npa));
            if (email != null && !email.isBlank()) {
                try {
                    mailService.sendHtmlEmail(email.trim(), "Registrasi Peserta " + kegiatan, htmlEmail(kegiatan, nama, npa));
                } catch (Exception e) {
                    log.error("Email pendaftaran {} gagal: {}", kegiatan, e.getMessage());
                }
            }
        });
        return new PendaftaranHasilDto(id, nama, email == null ? null : samarkanEmail(email.trim()), "INIT");
    }

    private void tolakGanda(JenisPkp j, String npa) {
        String kolom = String.join(", ", j.kolomNilai.values());
        for (Map<String, Object> r : jdbc.queryForList("select status, " + kolom + " from " + j.tabel
                + " where npa = ? and deleted_at is null", npa)) {
            String kegiatan = j.tam ? "TAM" : "PKP";
            if (!"APPROVED_BY_PP".equals(r.get("status"))) {
                throw new BusinessException(HttpStatus.CONFLICT, "MASIH_DIPROSES",
                        "NPA " + npa + " sudah terdaftar sebagai peserta " + kegiatan + " dan masih diproses.");
            }
            List<String> nilai = j.kolomNilai.values().stream().map(k -> teks(r.get(k))).toList();
            if ("LULUS".equals(PkpService.kelulusan(nilai))) {
                throw new BusinessException(HttpStatus.CONFLICT, "SUDAH_LULUS", "NPA " + npa + " sudah lulus " + kegiatan + ".");
            }
        }
    }

    private Map<String, Object> anggotaAktif(String npa) {
        String n = bersih(npa);
        if (!NPA.matcher(n).matches()) {
            throw salah("NPA_TIDAK_VALID", "Format NPA: 2 digit, titik, 4 digit (mis. 04.0001).");
        }
        List<Map<String, Object>> r = jdbc.queryForList("""
                select a.npa, a.nama_lengkap, a.email, a.no_telpon, a.status_aktif, pc.nama_pc
                from t_anggota a left join t_pc pc on pc.kd_pc = a.pc
                where a.npa = ? and a.deleted_at is null limit 1""", n);
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "NPA_TIDAK_ADA", "NPA " + n + " tidak terdaftar. Periksa kembali atau hubungi admin PC.");
        }
        if (!"ACTIVE".equals(r.getFirst().get("status_aktif"))) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "BUKAN_ANGGOTA_AKTIF",
                    "Pendaftaran hanya untuk anggota aktif. Hubungi admin PC untuk memperbarui status keanggotaan.");
        }
        return r.getFirst();
    }

    static void periksaBerkas(Berkas b, Set<String> eks, String label, String jenis, List<String> galat) {
        if (b == null || b.isi() == null || b.isi().length == 0) {
            galat.add(label + " wajib diunggah.");
        } else if (!eks.contains(ekstensi(b.nama()))) {
            galat.add(label + " harus berupa " + jenis + ".");
        } else if (b.isi().length > MAKS_BERKAS) {
            galat.add(label + " maksimal 5 MB.");
        }
    }

    private void simpanBerkas(long id, Berkas b, Timestamp now, List<String> tersimpan) {
        String eks = ekstensi(b.nama());
        String dasar = dasar(b.nama());
        String nama = dasar + "_" + LocalDateTime.now().format(STEMPEL) + "." + eks;
        String kunci = "tam_file/" + nama;
        BerkasS3.simpan(storage, kunci, b.isi(), BerkasS3.tipeKonten(nama));
        tersimpan.add(kunci);
        jdbc.update("insert into t_pkp2_file (id_pkp2, path_folder, path, filetype, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                id, dasar, nama, eks, now, now);
    }

    /** Nama berkas tanpa ekstensi, hanya huruf/angka/-/_ (maks. 80). */
    public static String dasar(String nama) {
        String n = bersih(nama).replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1);
        int titik = n.lastIndexOf('.');
        n = (titik >= 0 ? n.substring(0, titik) : n).replaceAll("[^A-Za-z0-9_-]+", "_").replaceAll("^_+|_+$", "");
        if (n.isEmpty()) {
            n = "berkas";
        }
        return n.length() > 80 ? n.substring(0, 80) : n;
    }

    public static String ekstensi(String nama) {
        String n = bersih(nama);
        int titik = n.lastIndexOf('.');
        return titik < 0 ? "" : n.substring(titik + 1).toLowerCase(Locale.ROOT);
    }

    static String pesanWa(JenisPkp j, String nama, String npa) {
        return j.tam
                ? "Bismillahirrohmanirrohim\nAlhamdulillah, anti " + nama + " | " + npa + ". Data anti sudah terdaftar sebagai peserta TAM.\n"
                + "Admin AnnisaOnline\nاَلدُّنْيَا مَتَاعٌ وَخَيْرُ مَتَاعِ الدُّنْيَا الْمَرْأَةُ الصَّالِحَةُ\nBidang Administrasi PP. Pemudi Persis"
                : "_Bismillahirrohmanirrohim_\nAlhamdulillah, anti *" + nama + "* | *" + npa + "*. Data anti sudah terdaftar sebagai peserta PKP.\n"
                + "Admin AnnisaOnline\n_اَلدُّنْيَا مَتَاعٌ وَخَيْرُ مَتَاعِ الدُّنْيَا الْمَرْأَةُ الصَّالِحَةُ_\n*Bidang Administrasi PP. Pemudi Persis*";
    }

    static String htmlEmail(String kegiatan, String nama, String npa) {
        return AjuanService.bingkai("<p>Bismillahirrohmanirrohim,</p><p>Alhamdulillah, anti <b>" + html(nama) + "</b> | <b>" + html(npa)
                + "</b>. Data anti sudah terdaftar sebagai peserta " + kegiatan + ".</p><p>Admin AnnisaOnline<br>"
                + "اَلدُّنْيَا مَتَاعٌ وَخَيْرُ مَتَاعِ الدُّنْيَا الْمَرْأَةُ الصَّالِحَةُ<br>Bidang Administrasi PP. Pemudi Persis</p>");
    }

    private void kirimWa(String telp, String pesan) {
        if (telp == null || telp.isBlank()) {
            return;
        }
        try {
            whatsAppService.sendWelcomeNotification(telp, pesan);
        } catch (Exception e) {
            log.error("WhatsApp pendaftaran gagal: {}", e.getMessage());
        }
    }

    static String samarkan(String telp) {
        String t = bersih(telp);
        if (t.length() <= 6) {
            return "****";
        }
        return t.substring(0, 4) + "*".repeat(Math.max(2, t.length() - 8)) + t.substring(t.length() - 4);
    }

    /** rahma.contoh@example.com → ra***@example.com */
    public static String samarkanEmail(String email) {
        int at = email.indexOf('@');
        if (at < 1) {
            return "***";
        }
        return email.substring(0, Math.min(2, at)) + "***" + email.substring(at);
    }

    private void hapusAman(String kunci) {
        try {
            BerkasS3.hapus(storage, kunci);
        } catch (Exception e) {
            log.warn("Berkas {} gagal dibersihkan: {}", kunci, e.getMessage());
        }
    }

    private static LocalDate tanggal(String s) {
        String v = bersih(s);
        if (v.length() != 10) {
            return null;
        }
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String bersih(String s) {
        return s == null ? "" : s.trim();
    }

    private static String teks(Object v) {
        return v == null ? null : v.toString();
    }

    private static String html(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static BusinessException salah(String kode, String pesan) {
        return new BusinessException(HttpStatus.BAD_REQUEST, kode, pesan);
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

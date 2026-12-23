package id.or.persis.pemudi.annisaservice.service.ajuan;

import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranHasilDto;
import id.or.persis.pemudi.annisaservice.dto.publik.PengajuanPublikRequest;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.pkp.PendaftaranPkpService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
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
 * Time: 06.42
 */

/**
 * Formulir publik registrasi (t_rekap_caang / t_rekap_muhadloroh) & heregistrasi (t_her_registration). Berkas disimpan
 * dengan pola kunci aplikasi lama agar langsung terbaca oleh {@link AjuanService} di halaman admin.
 */
@Slf4j
@Service
@Transactional
public class PengajuanPublikService {

    static final int MAKS_BERKAS = 5 * 1024 * 1024;
    static final int MAKS_JUMLAH_BERKAS = 5;
    static final Set<String> EKS_EXCEL = Set.of("xls", "xlsx", "csv");
    static final Set<String> EKS_BUKTI = Set.of("jpg", "jpeg", "png", "webp");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern HP = Pattern.compile("^\\+?[0-9]{9,15}$");
    private static final DateTimeFormatter STEMPEL = DateTimeFormatter.ofPattern("ddMMyyyy_HHmmss");

    /** Berkas yang diunggah: nama asli & isi. */
    public record Berkas(String nama, byte[] isi) {
    }

    private final JdbcTemplate jdbc;
    private final StorageService storage;
    private final PenjagaPublik penjaga;
    private final MailService mailService;

    public PengajuanPublikService(JdbcTemplate jdbc, StorageService storage, PenjagaPublik penjaga, MailService mailService) {
        this.jdbc = jdbc;
        this.storage = storage;
        this.penjaga = penjaga;
        this.mailService = mailService;
    }

    public PendaftaranHasilDto registrasi(PengajuanPublikRequest req, List<Berkas> excel, List<Berkas> bukti, String ip) {
        if (req == null) {
            throw salah("DATA_TIDAK_VALID", "Data pengajuan kosong.");
        }
        JenisAjuan j = switch (bersih(req.jenis()).toUpperCase(Locale.ROOT)) {
            case "CAANG" -> JenisAjuan.REKAP_CAANG;
            case "PRAMARUF" -> JenisAjuan.REKAP_MUHADLOROH;
            default -> throw salah("JENIS_TIDAK_VALID", "Jenis registrasi harus calon anggota (ma'ruf) atau pra ma'ruf.");
        };
        return kirim(j, req, excel, bukti, ip);
    }

    public PendaftaranHasilDto heregistrasi(PengajuanPublikRequest req, List<Berkas> excel, List<Berkas> bukti, String ip) {
        if (req == null) {
            throw salah("DATA_TIDAK_VALID", "Data pengajuan kosong.");
        }
        return kirim(JenisAjuan.HEREGISTRASI, req, excel, bukti, ip);
    }

    private PendaftaranHasilDto kirim(JenisAjuan j, PengajuanPublikRequest req, List<Berkas> excel, List<Berkas> bukti, String ip) {
        penjaga.periksaKirim(ip, req.captcha(), req.situs());
        boolean registrasi = j != JenisAjuan.HEREGISTRASI;
        excel = excel == null ? List.of() : excel;
        bukti = bukti == null ? List.of() : bukti;
        List<String> galat = new ArrayList<>();
        String npa = bersih(req.npa());
        String nama = bersih(req.nama());
        String email = bersih(req.email());
        String hp = bersih(req.noHp()).replaceAll("[\\s-]", "");
        if (npa.isEmpty()) {
            galat.add("NPA wajib diisi.");
        }
        if (nama.isEmpty() || nama.length() > 100) {
            galat.add("Nama wajib diisi (maks. 100 karakter).");
        }
        if (!EMAIL.matcher(email).matches() || email.length() > 100) {
            galat.add("Email tidak valid.");
        }
        if (!HP.matcher(hp).matches()) {
            galat.add("Nomor HP tidak valid.");
        }
        LocalDate tanggal = null;
        if (registrasi) {
            tanggal = tanggal(req.tanggalMaruf());
            if (tanggal == null) {
                galat.add("Tanggal pelaksanaan tidak valid.");
            }
            if (req.jumlah() == null || req.jumlah() < 1 || req.jumlah() > 10_000) {
                galat.add("Jumlah peserta minimal 1.");
            }
        }
        periksa(excel, EKS_EXCEL, "Daftar peserta (Excel)", "XLS, XLSX, atau CSV", registrasi, galat);
        periksa(bukti, EKS_BUKTI, "Bukti transfer", "JPG, PNG, atau WEBP", true, galat);
        if (!galat.isEmpty()) {
            throw salah("DATA_TIDAK_VALID", "Data belum valid: " + String.join(" ", galat));
        }
        Integer ada = jdbc.queryForObject("select count(*) from t_anggota where npa = ? and deleted_at is null", Integer.class, npa);
        if (ada == null || ada == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "NPA_TIDAK_ADA", "NPA yang anda masukan tidak dikenali sistem.");
        }

        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        if (registrasi) {
            jdbc.update("insert into " + j.tabel + " (npa, name, email, phone_number, jumlah, tanggal_maruf, status, created_at, updated_at) "
                    + "values (?, ?, ?, ?, ?, ?, 'SUBMITTED', ?, ?)", npa, nama, email, hp, String.valueOf(req.jumlah()), tanggal.toString(), now, now);
        } else {
            jdbc.update("insert into t_her_registration (npa, name, email, phone_number, status, created_at, updated_at) "
                    + "values (?, ?, ?, ?, 'SUBMITTED', ?, ?)", npa, nama, email, hp, now, now);
        }
        long id = jdbc.queryForObject("select last_insert_id()", Long.class);
        List<String> tersimpan = new ArrayList<>();
        try {
            for (Berkas b : excel) {
                simpan(j, id, b, "excel", now, tersimpan);
            }
            for (Berkas b : bukti) {
                simpan(j, id, b, "image", now, tersimpan);
            }
        } catch (RuntimeException e) {
            tersimpan.forEach(this::hapusAman);
            throw e;
        }
        setelahRollback(() -> tersimpan.forEach(this::hapusAman));
        log.info("{} publik {} dari NPA {} ({} berkas, {})", j.label, id, npa, tersimpan.size(), ip);
        setelahCommit(() -> {
            try {
                mailService.sendHtmlEmail(email, registrasi ? "Data Ajuan Calon Anggota Telah Diterima" : "Heregistrasi Telah Diproses",
                        htmlEmail(registrasi));
            } catch (Exception e) {
                log.error("Email {} gagal: {}", j.label, e.getMessage());
            }
        });
        return new PendaftaranHasilDto(id, nama, email, "SUBMITTED");
    }

    static void periksa(List<Berkas> l, Set<String> eks, String label, String jenis, boolean wajib, List<String> galat) {
        if (l.isEmpty()) {
            if (wajib) {
                galat.add(label + " wajib diunggah.");
            }
            return;
        }
        if (l.size() > MAKS_JUMLAH_BERKAS) {
            galat.add(label + " maksimal " + MAKS_JUMLAH_BERKAS + " berkas.");
        }
        for (Berkas b : l) {
            if (b.isi() == null || b.isi().length == 0) {
                galat.add(label + " " + b.nama() + " kosong.");
            } else if (!eks.contains(PendaftaranPkpService.ekstensi(b.nama()))) {
                galat.add(label + " harus berupa " + jenis + ".");
            } else if (b.isi().length > MAKS_BERKAS) {
                galat.add(label + " maksimal 5 MB per berkas.");
            }
        }
    }

    /** Pola aplikasi lama: &lt;folder&gt;&lt;nama&gt;/&lt;nama&gt;_&lt;ddMMyyyy_HHmmss&gt;.&lt;ext&gt;, path_folder = nama. */
    private void simpan(JenisAjuan j, long id, Berkas b, String tipe, Timestamp now, List<String> tersimpan) {
        String dasar = PendaftaranPkpService.dasar(b.nama());
        String eks = PendaftaranPkpService.ekstensi(b.nama());
        String nama = dasar + "_" + LocalDateTime.now().format(STEMPEL) + "." + eks;
        String kunci = j.kunci(dasar, nama);
        if (tersimpan.contains(kunci)) {
            nama = dasar + "_" + LocalDateTime.now().format(STEMPEL) + "_" + (tersimpan.size() + 1) + "." + eks;
            kunci = j.kunci(dasar, nama);
        }
        BerkasS3.simpan(storage, kunci, b.isi(), BerkasS3.tipeKonten(nama));
        tersimpan.add(kunci);
        jdbc.update("insert into " + j.tabelBerkas + " (" + j.kolomInduk + ", path_folder, path, filetype, created_at, updated_at) "
                + "values (?, ?, ?, ?, ?, ?)", id, dasar, nama, tipe, now, now);
    }

    static String htmlEmail(boolean registrasi) {
        String isi = registrasi
                ? "Rekap Ajuan Data Calon Anggota Pemudi Persis " + LocalDate.now().getYear() + " ukhti sudah diterima."
                : "pengajuan Heregistrasi Anggota Pemudi Persis " + LocalDate.now().getYear() + " anti sudah diterima.";
        return AjuanService.bingkai("<p>Alhamdulillahirobbil 'alamin,</p><p>Jazakumullohu khoiron katsiron, " + isi
                + " Silahkan tunggu email konfirmasi/approval dari Admin Annisa Online di kotak masuk email masing-masing.</p>"
                + "<p>اَلدُّنْيَا مَتَاعٌ وَخَيْرُ مَتَاعِ الدُّنْيَا الْمَرْأَةُ الصَّالِحَةُ<br>Bidang Administrasi PP. Pemudi Persis</p>");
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

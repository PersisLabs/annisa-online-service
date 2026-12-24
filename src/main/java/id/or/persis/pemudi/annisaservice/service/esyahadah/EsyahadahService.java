package id.or.persis.pemudi.annisaservice.service.esyahadah;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.esyahadah.CsvMarufHasilDto;
import id.or.persis.pemudi.annisaservice.dto.esyahadah.EsyahadahDto;
import id.or.persis.pemudi.annisaservice.dto.esyahadah.TerbitRequest;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.ajuan.AjuanService;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.caang.CaangService;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.pkp.PkpService;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 04.44
 */

/**
 * e-Syahadah ma'ruf, pra ma'ruf, dan PKP. Baris & nomor urut disimpan di tabel lama; PDF dibuat saat diminta dan
 * dikirim sebagai lampiran email (tidak lagi diunggah ke S3). Satu referensi mendapat satu nomor.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class EsyahadahService {

    public record Unduhan(String nama, byte[] isi) {
    }

    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID"));
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("ddMMyyyy");

    private final JdbcTemplate jdbc;
    private final CakupanAnggota cakupanAnggota;
    private final EsyahadahPdf pdf;
    private final StorageService storage;
    private final MailService mailService;
    private final WhatsAppService whatsAppService;

    // ------------------------------------------------------------------ penerbitan (dipakai alur lain)

    /**
     * Terbitkan e-Syahadah untuk referensi; bila sudah ada, nomor lama dipakai (tempat/tanggal diperbarui bila
     * diberikan). Mengunci tabel counter agar nomor tidak ganda.
     */
    public long terbitkan(JenisSyahadah j, String ref, String tempat, LocalDate tanggal) {
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        List<Map<String, Object>> ada = jdbc.queryForList(
                "select id from " + j.tabel + " where " + j.kolomRef + " = ? order by id desc limit 1", ref);
        if (!ada.isEmpty()) {
            long id = ((Number) ada.getFirst().get("id")).longValue();
            if (!j.pelatihan() && tanggal != null) {
                jdbc.update("update " + j.tabel + " set tempat_maruf = ?, tanggal_maruf = ?, tahun = ?, bulan = ?, updated_at = ? where id = ?",
                        tempat, tanggal.toString(), tanggal.getYear(), tanggal.getMonthValue(), now, id);
            }
            return id;
        }
        int nomor = nomorBerikutnya(j, ref);
        LocalDate t = tanggal == null ? LocalDate.now() : tanggal;
        if (j.pelatihan()) {
            jdbc.update("insert into " + j.tabel + " (" + j.kolomRef + ", tahun, bulan, no_urut, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                    ref, LocalDate.now().getYear(), LocalDate.now().getMonthValue(), String.valueOf(nomor), now, now);
        } else {
            // Tanggal sebagai teks yyyy-MM-dd: tersimpan 00:00:00 tanpa geser zona waktu.
            jdbc.update("insert into " + j.tabel + " (" + j.kolomRef + ", tahun, bulan, no_urut, tempat_maruf, tanggal_maruf, created_at, updated_at)"
                    + " values (?, ?, ?, ?, ?, ?, ?, ?)", ref, t.getYear(), t.getMonthValue(), String.valueOf(nomor), tempat, t.toString(), now, now);
        }
        long id = jdbc.queryForObject("select max(id) from " + j.tabel + " where " + j.kolomRef + " = ?", Long.class, ref);
        log.info("e-Syahadah {} no {} terbit untuk {}", j, nomor, ref);
        if (j.pelatihan()) {
            catatTafiq(j, ref, id);
        }
        return id;
    }

    /**
     * Peserta PKP/TAM yang LULUS: tambah riwayat pengaderan (t_anggota_tafiq) dan naikkan level tafiq anggota
     * (PKP = 2, TAM = 3; tidak pernah turun), seperti ApprovalPkp*Processor Laravel. Belum/tidak lulus: tidak berubah.
     */
    void catatTafiq(JenisSyahadah j, String ref, long idEsyahadah) {
        List<Map<String, Object>> rows = jdbc.queryForList("select c.id_anggota, p.lokasi, cast(p.tanggal_pkp as date) mulai, "
                + (j == JenisSyahadah.TAM ? "cast(coalesce(p.tanggal_pkp_end, p.tanggal_pkp) as date)" : "cast(p.tanggal_pkp as date)")
                + " selesai, " + String.join(", ", kolomNilai(j).stream().map(k -> "p." + k).toList())
                + " from " + (j == JenisSyahadah.TAM ? "t_pkp2" : "t_pkp1") + " p join t_anggota c on c.npa = p.npa and c.deleted_at is null"
                + " where p.id = ? and p.deleted_at is null", ref);
        if (rows.isEmpty() || !lulusPelatihan(j, rows.getFirst())) {
            return;
        }
        Map<String, Object> r = rows.getFirst();
        String idAnggota = teks(r.get("id_anggota"));
        String level = j == JenisSyahadah.TAM ? "TAM" : "PKP";
        Integer ada = jdbc.queryForObject("select count(*) from t_anggota_tafiq where id_anggota = ? and level_tafiq = ? "
                + "and id_esyahadah = ? and deleted_at is null", Integer.class, idAnggota, level, idEsyahadah);
        if (ada == null || ada == 0) {
            String lokasi = teks(r.get("lokasi"));
            jdbc.update("insert into t_anggota_tafiq (id_anggota, tanggal_masuk, tanggal_selesai, lokasi, id_esyahadah, level_tafiq) "
                    + "values (?, ?, ?, ?, ?, ?)", idAnggota, r.get("mulai"), r.get("selesai"),
                    lokasi == null ? "-" : (lokasi.length() > 100 ? lokasi.substring(0, 100) : lokasi), idEsyahadah, level);
        }
        jdbc.update("update t_anggota set level_tafiq = greatest(coalesce(level_tafiq, 0), ?) where id_anggota = ?",
                j == JenisSyahadah.TAM ? 3 : 2, idAnggota);
        log.info("Tafiq {} dicatat untuk anggota {} (e-Syahadah #{})", level, idAnggota, idEsyahadah);
    }

    /** Kolom nilai pelatihan (urutan cetak di e-Syahadah). */
    static List<String> kolomNilai(JenisSyahadah j) {
        return j == JenisSyahadah.TAM
                ? List.of("team_building", "trainer_skill", "eksplorasi_minat_bakat", "diskusi")
                : List.of("kepemimpinan", "manajemen_organisasi", "teknik_menyelesaikan_masalah");
    }

    private int nomorBerikutnya(JenisSyahadah j, String ref) {
        List<Map<String, Object>> c = jdbc.queryForList("select id, counter from " + j.tabelCounter + " order by id limit 1 for update");
        int tahun = LocalDate.now().getYear();
        if (c.isEmpty()) {
            if (j.kolomRefCounter == null) {
                jdbc.update("insert into " + j.tabelCounter + " (year, counter) values (?, 1)", tahun);
            } else {
                jdbc.update("insert into " + j.tabelCounter + " (year, counter, " + j.kolomRefCounter + ") values (?, 1, ?)", tahun, ref);
            }
            return 1;
        }
        Object v = c.getFirst().get("counter");
        int berikut = (v == null ? 0 : ((Number) v).intValue()) + 1;
        Object idc = c.getFirst().get("id");
        if (j.kolomRefCounter == null) {
            jdbc.update("update " + j.tabelCounter + " set counter = ?, year = ? where id = ?", berikut, tahun, idc);
        } else {
            jdbc.update("update " + j.tabelCounter + " set counter = ?, year = ?, " + j.kolomRefCounter + " = ? where id = ?",
                    berikut, tahun, ref, idc);
        }
        return berikut;
    }

    /** Kirim e-Syahadah (email berlampiran PDF, dan WhatsApp bila wa) setelah transaksi berhasil. */
    public void kirimSetelahCommit(JenisSyahadah j, long id, boolean wa) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    kirimAman(j, id, wa);
                }
            });
        } else {
            kirimAman(j, id, wa);
        }
    }

    private void kirimAman(JenisSyahadah j, long id, boolean wa) {
        try {
            kirim(j, id, wa);
        } catch (Exception e) {
            log.error("e-Syahadah {} #{} gagal dikirim: {}", j, id, e.getMessage());
        }
    }

    /**
     * Kirim sekarang: email berlampiran PDF lalu WhatsApp (bila wa). WhatsApp tetap dikirim walau email gagal;
     * kegagalan email dilempar setelahnya. Mengembalikan alamat email tujuan.
     */
    String kirim(JenisSyahadah j, long id, boolean wa) {
        Map<String, Object> r = data(j, id);
        String nama = teks(r.get("nama_lengkap"));
        String npa = teks(r.get("npa"));
        String email = teks(r.get("email"));
        String telp = teks(r.get("no_telpon"));
        boolean lulus = !j.pelatihan() || lulusPelatihan(j, r);
        RuntimeException gagalEmail = null;
        if (email != null && !email.isBlank()) {
            // Templat belum/tidak tersedia: jangan kirim apa pun (WhatsApp menyebut e-Syahadah sudah dikirim ke email).
            byte[] isi = pdf.buat(lembar(j, r));
            try {
                mailService.sendHtmlEmailWithAttachment(email.trim(), subjek(j, lulus),
                        AjuanService.bingkai(htmlEmail(j, nama, npa, lulus)), j.namaBerkas(nama), isi, "application/pdf");
            } catch (RuntimeException e) {
                gagalEmail = e;
            }
        }
        if (wa && telp != null && !telp.isBlank()) {
            try {
                whatsAppService.sendWelcomeNotification(telp, pesanWa(j, nama, npa, lulus));
            } catch (Exception e) {
                log.error("WhatsApp e-Syahadah {} #{} gagal: {}", j, id, e.getMessage());
            }
        }
        if (gagalEmail != null) {
            throw gagalEmail;
        }
        return email;
    }

    // ------------------------------------------------------------------ API admin & pemilik

    @Transactional(readOnly = true)
    public List<EsyahadahDto> daftar(Jwt jwt, JenisSyahadah j) {
        wajibBaca(jwt, j);
        List<Object> isi = new ArrayList<>();
        String w = CaangService.cakupanSql(cakupanAnggota.dari(jwt), isi);
        return jdbc.queryForList(sql(j) + " where 1 = 1" + w + " order by e.id desc", isi.toArray())
                .stream().map(r -> dto(j, r)).toList();
    }

    @Transactional(readOnly = true)
    public Unduhan unduh(Jwt jwt, JenisSyahadah j, String ref) {
        Map<String, Object> r = milikAtauCakupan(jwt, j, ref);
        String nama = teks(r.get("nama_lengkap"));
        return new Unduhan(j.namaBerkas(nama), pdf.buat(lembar(j, r)));
    }

    /** Terbit manual untuk data yang sudah memenuhi syarat (atau kembalikan yang sudah ada). */
    public EsyahadahDto terbitkanManual(Jwt jwt, JenisSyahadah j, String ref, TerbitRequest req) {
        wajibUbah(jwt, j);
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        Map<String, Object> pemilik = pemilik(j, c, ref);
        String tempat;
        LocalDate tanggal;
        switch (j) {
            case MARUF -> {
                tempat = req == null ? null : bersih(req.tempat());
                tanggal = req == null ? null : tanggal(req.tanggal());
                if (tempat == null || tanggal == null) {
                    if (cari(j, ref) == null) {
                        throw salah("DATA_MARUF_KURANG", "Tempat dan tanggal ma'ruf wajib diisi.");
                    }
                    tempat = null;
                    tanggal = null;
                }
            }
            case PRAMARUF -> {
                if (!"APPROVED_BY_PP".equals(teks(pemilik.get("status")))) {
                    throw salah("BELUM_DISETUJUI_PP", "e-Syahadah pra ma'ruf terbit setelah disetujui PP.");
                }
                tempat = teks(pemilik.get("tempat_maruf"));
                tanggal = tanggalDb(pemilik.get("maruf_mulai"));
            }
            default -> {
                if (!"APPROVED_BY_PP".equals(teks(pemilik.get("status")))) {
                    throw salah("BELUM_DISETUJUI_PP", "e-Syahadah " + j.label + " terbit setelah disetujui PP.");
                }
                if (!nilaiLengkap(j, pemilik)) {
                    throw salah("NILAI_BELUM_LENGKAP", "Lengkapi nilai " + j.label + " sebelum menerbitkan e-Syahadah.");
                }
                tempat = null;
                tanggal = null;
            }
        }
        long id = terbitkan(j, ref, tempat, tanggal);
        log.info("e-Syahadah {} #{} diterbitkan manual oleh {}", j, id, jwt.getSubject());
        return dto(j, data(j, id));
    }

    /** Kirim ulang email (dan WhatsApp) e-Syahadah yang sudah terbit. */
    @Transactional(readOnly = true)
    public String kirimUlang(Jwt jwt, JenisSyahadah j, String ref) {
        wajibUbah(jwt, j);
        pemilik(j, cakupanAnggota.dari(jwt), ref);
        Long id = cari(j, ref);
        if (id == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "ESYAHADAH_BELUM_ADA", "e-Syahadah belum diterbitkan.");
        }
        Map<String, Object> r = data(j, id);
        if (teks(r.get("email")) == null || teks(r.get("email")).isBlank()) {
            throw salah("EMAIL_KOSONG", "Email peserta belum diisi.");
        }
        try {
            return kirim(j, id, true);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_GAGAL", "Email e-Syahadah gagal dikirim. Coba lagi nanti.");
        }
    }

    /**
     * CSV ma'ruf (format lama): kolom no, npa, tempat_maruf, tanggal (ddMMyyyy atau yyyy-MM-dd); baris pertama
     * judul. Hanya tingkat PP. Notifikasi dikirim setelah semua baris tersimpan.
     */
    public CsvMarufHasilDto unggahCsvMaruf(Jwt jwt, InputStream csv) {
        Akses.wajibSalahSatu(jwt, "anggota.update_");
        if (CaangService.levelUser(cakupanAnggota.dari(jwt)) != 0) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "KHUSUS_PP", "Penerbitan e-Syahadah ma'ruf massal hanya oleh PP.");
        }
        List<String[]> baris = bacaCsv(csv);
        List<CsvMarufHasilDto.Terbit> ok = new ArrayList<>();
        List<CsvMarufHasilDto.Lewat> lewat = new ArrayList<>();
        List<Long> kirim = new ArrayList<>();
        for (int i = 1; i < baris.size(); i++) {
            String[] k = baris.get(i);
            int no = i + 1;
            String npa = k.length > 1 ? bersih(k[1]) : null;
            if (npa == null) {
                lewat.add(new CsvMarufHasilDto.Lewat(no, null, "NPA kosong."));
                continue;
            }
            String tempat = k.length > 2 ? bersih(k[2]) : null;
            LocalDate tgl = k.length > 3 ? tanggalCsv(k[3]) : null;
            if (tempat == null || tgl == null) {
                lewat.add(new CsvMarufHasilDto.Lewat(no, npa, "Tempat atau tanggal ma'ruf kosong/tidak valid (ddMMyyyy)."));
                continue;
            }
            List<Map<String, Object>> a = jdbc.queryForList(
                    "select id_anggota, nama_lengkap from t_anggota where npa = ? and deleted_at is null", npa);
            if (a.isEmpty()) {
                lewat.add(new CsvMarufHasilDto.Lewat(no, npa, "NPA tidak dikenal."));
                continue;
            }
            String idAnggota = teks(a.getFirst().get("id_anggota"));
            boolean baru = cari(JenisSyahadah.MARUF, idAnggota) == null;
            long id = terbitkan(JenisSyahadah.MARUF, idAnggota, tempat, tgl);
            Map<String, Object> r = data(JenisSyahadah.MARUF, id);
            ok.add(new CsvMarufHasilDto.Terbit(no, npa, teks(a.getFirst().get("nama_lengkap")), nomor(JenisSyahadah.MARUF, r), baru));
            kirim.add(id);
        }
        kirim.forEach(id -> kirimSetelahCommit(JenisSyahadah.MARUF, id, true));
        log.info("CSV e-Syahadah ma'ruf oleh {}: {} terbit, {} dilewati", jwt.getSubject(), ok.size(), lewat.size());
        return new CsvMarufHasilDto(ok, lewat);
    }

    // ------------------------------------------------------------------ data

    static String sql(JenisSyahadah j) {
        return switch (j) {
            case MARUF -> """
                    select e.id, e.id_anggota ref, e.no_urut, e.bulan, e.tahun, e.tempat_maruf tempat,
                           cast(e.tanggal_maruf as char) tanggal, cast(e.created_at as char) dibuat, c.npa, c.nama_lengkap,
                           c.email, c.no_telpon, c.foto, pc.nama_pc
                    from t_esyahadah_maruf e
                             join t_anggota c on c.id_anggota = e.id_anggota and c.deleted_at is null
                             left join t_pc pc on pc.kd_pc = c.pc""";
            case PRAMARUF -> """
                    select e.id, e.id_muhadloroh ref, e.no_urut, e.bulan, e.tahun, e.tempat_maruf tempat,
                           cast(e.tanggal_maruf as char) tanggal, cast(e.created_at as char) dibuat, null npa, c.nama_lengkap,
                           c.email, c.no_telpon, c.foto, pc.nama_pc
                    from t_esyahadah_pramaruf e
                             join t_muhadloroh c on c.id_muhadloroh = e.id_muhadloroh and c.deleted_at is null
                             left join t_pc pc on pc.kd_pc = c.pc""";
            case TAM -> """
                    select e.id, e.id_pkp2 ref, e.no_urut, e.bulan, e.tahun, p.lokasi tempat,
                           cast(p.tanggal_pkp as char) tanggal, cast(e.created_at as char) dibuat, c.npa, c.nama_lengkap,
                           c.email, c.no_telpon, c.foto, pc.nama_pc, p.team_building, p.trainer_skill,
                           p.eksplorasi_minat_bakat, p.diskusi
                    from t_esyahadah_pkp2 e
                             join t_pkp2 p on p.id = e.id_pkp2 and p.deleted_at is null
                             join t_anggota c on c.npa = p.npa and c.deleted_at is null
                             left join t_pc pc on pc.kd_pc = c.pc""";
            case PKP1 -> """
                    select e.id, e.id_pkp1 ref, e.no_urut, e.bulan, e.tahun, p.lokasi tempat,
                           cast(p.tanggal_pkp as char) tanggal, cast(e.created_at as char) dibuat, c.npa, c.nama_lengkap,
                           c.email, c.no_telpon, c.foto, pc.nama_pc, p.kepemimpinan, p.manajemen_organisasi,
                           p.teknik_menyelesaikan_masalah
                    from t_esyahadah_pkp1 e
                             join t_pkp1 p on p.id = e.id_pkp1 and p.deleted_at is null
                             join t_anggota c on c.npa = p.npa and c.deleted_at is null
                             left join t_pc pc on pc.kd_pc = c.pc""";
        };
    }

    private Map<String, Object> data(JenisSyahadah j, long id) {
        List<Map<String, Object>> r = jdbc.queryForList(sql(j) + " where e.id = ?", id);
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "ESYAHADAH_BELUM_ADA", "e-Syahadah tidak ditemukan.");
        }
        return r.getFirst();
    }

    /** Apakah referensi sudah punya e-Syahadah. */
    @Transactional(readOnly = true)
    public boolean sudahTerbit(JenisSyahadah j, String ref) {
        return cari(j, ref) != null;
    }

    private Long cari(JenisSyahadah j, String ref) {
        List<Map<String, Object>> r = jdbc.queryForList(
                "select id from " + j.tabel + " where " + j.kolomRef + " = ? order by id desc limit 1", ref);
        return r.isEmpty() ? null : ((Number) r.getFirst().get("id")).longValue();
    }

    /** Pemilik referensi dalam cakupan admin (404 bila tidak ada / di luar cakupan). */
    private Map<String, Object> pemilik(JenisSyahadah j, CakupanWilayah c, String ref) {
        List<Object> isi = new ArrayList<>();
        String w = CaangService.cakupanSql(c, isi);
        isi.add(ref);
        String q = switch (j) {
            case MARUF -> "select c.id_anggota, c.npa from t_anggota c where c.deleted_at is null" + w + " and c.id_anggota = ?";
            case PRAMARUF -> "select c.id_muhadloroh, c.status, c.tempat_maruf, cast(c.tanggal_maruf_start as char) maruf_mulai "
                    + "from t_muhadloroh c where c.deleted_at is null" + w + " and c.id_muhadloroh = ?";
            case PKP1 -> "select p.id, p.status, p.kepemimpinan, p.manajemen_organisasi, p.teknik_menyelesaikan_masalah, c.npa "
                    + "from t_pkp1 p join t_anggota c on c.npa = p.npa and c.deleted_at is null where p.deleted_at is null" + w + " and p.id = ?";
            case TAM -> "select p.id, p.status, p.team_building, p.trainer_skill, p.eksplorasi_minat_bakat, p.diskusi, c.npa "
                    + "from t_pkp2 p join t_anggota c on c.npa = p.npa and c.deleted_at is null where p.deleted_at is null" + w + " and p.id = ?";
        };
        List<Map<String, Object>> r = jdbc.queryForList(q, isi.toArray());
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "DATA_TIDAK_ADA",
                    "Data tidak ditemukan atau di luar cakupan wilayah ukhti.");
        }
        return r.getFirst();
    }

    /** Pemilik (NPA = pengguna) boleh mengunduh ma'ruf/PKP miliknya; selain itu admin dengan izin baca & cakupan. */
    private Map<String, Object> milikAtauCakupan(Jwt jwt, JenisSyahadah j, String ref) {
        Long id = cari(j, ref);
        Map<String, Object> r = id == null ? null : data(j, id);
        boolean milik = r != null && j != JenisSyahadah.PRAMARUF && jwt.getSubject() != null
                && jwt.getSubject().equals(teks(r.get("npa")));
        if (!milik) {
            wajibBaca(jwt, j);
            pemilik(j, cakupanAnggota.dari(jwt), ref);
        }
        if (r == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "ESYAHADAH_BELUM_ADA", "e-Syahadah belum diterbitkan.");
        }
        return r;
    }

    private static void wajibBaca(Jwt jwt, JenisSyahadah j) {
        switch (j) {
            case MARUF -> Akses.wajibSalahSatu(jwt, "anggota.read_");
            case PRAMARUF -> Akses.wajib(jwt, "muhadloroh.read");
            case PKP1 -> Akses.wajib(jwt, "pkp1.read");
            case TAM -> Akses.wajib(jwt, "pkp2.read");
        }
    }

    private static void wajibUbah(Jwt jwt, JenisSyahadah j) {
        switch (j) {
            case MARUF -> Akses.wajibSalahSatu(jwt, "anggota.update_");
            case PRAMARUF -> Akses.wajib(jwt, "muhadloroh.update");
            case PKP1 -> Akses.wajib(jwt, "pkp1.update");
            case TAM -> Akses.wajib(jwt, "pkp2.update");
        }
    }

    EsyahadahPdf.Lembar lembar(JenisSyahadah j, Map<String, Object> r) {
        List<String> nilai = j.pelatihan() ? kolomNilai(j).stream().map(k -> teks(r.get(k))).toList() : null;
        return new EsyahadahPdf.Lembar(j, j == JenisSyahadah.MARUF ? nomor(j, r) : null, teks(r.get("nama_lengkap")),
                teks(r.get("nama_pc")), teks(r.get("tempat")), tampilTanggal(r.get("tanggal")), nilai, foto(j, teks(r.get("foto"))));
    }

    private byte[] foto(JenisSyahadah j, String foto) {
        if (foto == null || foto.isBlank() || foto.equals("default.png")) {
            return null;
        }
        try {
            return BerkasS3.ambil(storage, (j == JenisSyahadah.PRAMARUF ? "images/muhadoroh/" : "images/anggota/") + foto);
        } catch (Exception e) {
            log.warn("Foto e-Syahadah {} tidak tersedia ({}), memakai foto default", foto, e.getMessage());
            return null;
        }
    }

    static EsyahadahDto dto(JenisSyahadah j, Map<String, Object> r) {
        return new EsyahadahDto(((Number) r.get("id")).longValue(), j.name(), teks(r.get("ref")), nomor(j, r), teks(r.get("npa")),
                teks(r.get("nama_lengkap")), teks(r.get("email")), teks(r.get("nama_pc")), teks(r.get("tempat")),
                tanggalTeks(r.get("tanggal")), teks(r.get("dibuat")));
    }

    /** Ma'ruf: 000081/A.6.2/M/B.3-C.1/bulan/tahun (format lama); lainnya: nomor urut saja. */
    static String nomor(JenisSyahadah j, Map<String, Object> r) {
        String no = teks(r.get("no_urut"));
        if (no == null) {
            return null;
        }
        if (j != JenisSyahadah.MARUF) {
            return no;
        }
        try {
            return "%06d/A.6.2/M/B.3-C.1/%s/%s".formatted(Integer.parseInt(no.trim()), teks(r.get("bulan")), teks(r.get("tahun")));
        } catch (NumberFormatException e) {
            return no;
        }
    }

    static boolean nilaiLengkap(JenisSyahadah j, Map<String, Object> r) {
        return kolomNilai(j).stream().allMatch(k -> teks(r.get(k)) != null);
    }

    /** Aturan kelulusan PKP/TAM mengikuti modul PKP (rata-rata ≥ 2 dan tanpa D). */
    static boolean lulusPelatihan(JenisSyahadah j, Map<String, Object> r) {
        return "LULUS".equals(PkpService.kelulusan(kolomNilai(j).stream().map(k -> teks(r.get(k))).toList()));
    }

    // ------------------------------------------------------------------ teks notifikasi (mengikuti teks lama)

    static String subjek(JenisSyahadah j, boolean lulus) {
        return switch (j) {
            case MARUF -> "E-Syahadah Ma'ruf Pemudi PERSIS";
            case PRAMARUF -> "Pramaruf Pemudi PERSIS";
            case PKP1 -> lulus ? "Selamat Anti Lulus PKP" : "Informasi Hasil PKP";
            case TAM -> lulus ? "Selamat Anti Lulus TAM" : "Informasi Hasil TAM";
        };
    }

    static String htmlEmail(JenisSyahadah j, String nama, String npa, boolean lulus) {
        String n = html(nama);
        return switch (j) {
            case MARUF -> "<p>Bismillahirrohmanirrohim,</p><p>Ahlan wa sahlan bi washiyyati rosulillah ukhti <b>" + n
                    + "</b>. Selamat bergabung di Jam'iyyah Pemudi Persatuan Islam (PERSIS) dengan NPA <b>" + html(npa) + "</b>.</p>"
                    + "<p>E-Syahadah Ma'ruf ukhti terlampir pada email ini dan dapat diunduh kembali di Annisa Online.</p>";
            case PRAMARUF -> "<p>Bismillahirrohmanirrohim,</p><p>Ahlan wa sahlan bi washiyyati rosulillah teh <b>" + n
                    + "</b>.</p><p>Syukron Katsiron Anti telah mengikuti Pra-Maruf Pemudi Persatuan Islam (PERSIS).</p>"
                    + "<p>E-Syahadah ukhti terlampir pada email ini.</p>";
            case PKP1, TAM -> lulus
                    ? "<p>Assalamu'alaikum Warahmatullahi Wabarakatuh</p><p>Alhamdulillah, Anti <b>" + n + "</b> (" + html(npa)
                    + ") telah dinyatakan <b>LULUS</b> dalam " + namaPelatihan(j) + ".</p>"
                    + "<p>E-Syahadah terlampir pada email ini.</p><p>Barakallahu fiikum,</p>"
                    : "<p>Assalamu'alaikum Warahmatullahi Wabarakatuh</p><p>Kepada Anti <b>" + n + "</b> (" + html(npa) + "),</p>"
                    + "<p>Mohon maaf, hasil evaluasi " + namaPelatihan(j) + " Anti belum memenuhi kriteria kelulusan.</p>"
                    + "<p>E-Syahadah terlampir pada email ini. Untuk informasi lebih lanjut, silakan hubungi admin Annisa Online.</p>"
                    + "<p>Barakallahu fiikum,</p>";
        };
    }

    static String pesanWa(JenisSyahadah j, String nama, String npa, boolean lulus) {
        String penutup = "\n\nAdmin AnnisaOnline\n_اَلدُّنْيَا مَتَاعٌ وَخَيْرُ مَتَاعِ الدُّنْيَا الْمَرْأَةُ الصَّالِحَةُ_\n*Bidang Administrasi PP. Pemudi Persis*";
        return switch (j) {
            case MARUF -> "_Bismillahirrohmanirrohim_\n\nAhlan wa sahlan ukhti *" + nama + "* | *" + npa + "*.\n\n"
                    + "📜 *E-Syahadah Ma'ruf* telah dikirim ke email ukhti dan dapat diunduh di Annisa Online." + penutup;
            case PRAMARUF -> "_Bismillahirrohmanirrohim_\n\nAhlan wa sahlan bi washiyyati rosulillah teh *" + nama + "*.\n\n"
                    + "Syukron Katsiron Anti telah mengikuti Pra-Maruf Pemudi Persatuan Islam (PERSIS).\n\n"
                    + "📜 *E-Syahadah* ukhti telah dikirim ke email." + penutup;
            case PKP1, TAM -> lulus
                    ? "_Bismillahirrohmanirrohim_\n\n*Selamat! Anti Dinyatakan LULUS " + j.label + "* 🎉\n\nAlhamdulillah, Anti *" + nama + "* | *" + npa
                    + "*\n\nTelah dinyatakan *LULUS* dalam " + namaPelatihan(j) + ".\n\n"
                    + "📜 *E-Syahadah* telah dikirim ke email Anti dan dapat diunduh di Annisa Online.\n\nBarakallahu fiikum" + penutup
                    : "_Bismillahirrohmanirrohim_\n\n*Informasi Hasil " + j.label + "*\n\nKepada Anti *" + nama + "* | *" + npa + "*\n\n"
                    + "Mohon maaf, hasil evaluasi " + namaPelatihan(j) + " Anti belum memenuhi kriteria kelulusan.\n\n"
                    + "Tetap semangat dan terus belajar! 💪\n\n📜 *E-Syahadah* telah dikirim ke email Anti.\n\n"
                    + "Untuk informasi lebih lanjut, silakan hubungi admin." + penutup;
        };
    }

    static String namaPelatihan(JenisSyahadah j) {
        return j == JenisSyahadah.TAM ? "Tadrib Al-Mudarrib (TAM)" : "Pelatihan Kader Pemudi (PKP)";
    }

    // ------------------------------------------------------------------ bantuan

    static List<String[]> bacaCsv(InputStream in) {
        List<String[]> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String l = line.startsWith("\uFEFF") ? line.substring(1) : line;
                char sep = l.indexOf(';') >= 0 && l.indexOf(',') < 0 ? ';' : ',';
                out.add(pecah(l, sep));
            }
        } catch (IOException e) {
            throw salah("CSV_TIDAK_TERBACA", "Berkas CSV tidak dapat dibaca.");
        }
        if (out.size() < 2) {
            throw salah("CSV_KOSONG", "CSV belum berisi data (baris pertama adalah judul kolom).");
        }
        return out;
    }

    /** Pecah satu baris CSV sederhana (mendukung nilai berpetik). */
    static String[] pecah(String l, char sep) {
        List<String> k = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean petik = false;
        for (int i = 0; i < l.length(); i++) {
            char ch = l.charAt(i);
            if (ch == '"') {
                if (petik && i + 1 < l.length() && l.charAt(i + 1) == '"') {
                    sb.append('"');
                    i++;
                } else {
                    petik = !petik;
                }
            } else if (ch == sep && !petik) {
                k.add(sb.toString().trim());
                sb.setLength(0);
            } else {
                sb.append(ch);
            }
        }
        k.add(sb.toString().trim());
        return k.toArray(String[]::new);
    }

    static LocalDate tanggalCsv(String s) {
        String v = bersih(s);
        if (v == null) {
            return null;
        }
        try {
            if (v.matches("\\d{7,8}")) {
                return LocalDate.parse(v.length() == 7 ? "0" + v : v, DMY);
            }
            return LocalDate.parse(v.length() > 10 ? v.substring(0, 10) : v);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static LocalDate tanggal(String s) {
        String v = bersih(s);
        if (v == null) {
            return null;
        }
        try {
            return LocalDate.parse(v.length() > 10 ? v.substring(0, 10) : v);
        } catch (DateTimeParseException e) {
            throw salah("TANGGAL_TIDAK_VALID", "Tanggal ma'ruf harus berformat yyyy-MM-dd.");
        }
    }

    /** Tanggal dari kolom DB (teks yyyy-MM-dd...), null bila kosong/0000. */
    public static LocalDate tanggalDb(Object v) {
        String s = tanggalTeks(v);
        return s == null ? null : LocalDate.parse(s);
    }

    static String tanggalTeks(Object v) {
        String s = teks(v);
        if (s == null || s.length() < 10 || s.startsWith("0000")) {
            return null;
        }
        return s.substring(0, 10);
    }

    static String tampilTanggal(Object v) {
        String s = tanggalTeks(v);
        return s == null ? "-" : LocalDate.parse(s).format(TGL);
    }

    private static String bersih(String s) {
        return s == null || s.isBlank() ? null : s.trim();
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
}

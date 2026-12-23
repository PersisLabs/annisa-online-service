package id.or.persis.pemudi.annisaservice.service.caang;

import id.or.persis.pemudi.annisaservice.dto.caang.CaangRequest;
import id.or.persis.pemudi.annisaservice.dto.publik.CekPramarufDto;
import id.or.persis.pemudi.annisaservice.dto.publik.DariPramarufRequest;
import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranCalonRequest;
import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranHasilDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.ajuan.AjuanService;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.berkas.FotoProfil;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 05.39
 */

/**
 * Formulir publik pendaftaran calon anggota (caang) & pra ma'ruf, serta pendaftaran caang dari data pra ma'ruf yang
 * sudah disetujui PP. Validasi data diri memakai aturan ubah caang; foto disimpan di S3 sebelum baris disisipkan dan
 * dihapus lagi bila penyimpanan baris gagal.
 */
@Slf4j
@Service
@Transactional
public class PendaftaranCalonService {

    static final List<String> HUBUNGAN = List.of("Ayah", "Ibu", "Istri", "Suami", "Anak");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final DateTimeFormatter STEMPEL = DateTimeFormatter.ofPattern("ddMMyyyy_HHmmss");

    private final JdbcTemplate jdbc;
    private final CaangService caangService;
    private final StorageService storage;
    private final PenjagaPublik penjaga;
    private final MailService mailService;
    private final WhatsAppService whatsAppService;
    private final String webUrl;

    public PendaftaranCalonService(JdbcTemplate jdbc, CaangService caangService, StorageService storage, PenjagaPublik penjaga,
                                   MailService mailService, WhatsAppService whatsAppService,
                                   @Value("${annisa.web-url:https://annisaonline.id}") String webUrl) {
        this.jdbc = jdbc;
        this.caangService = caangService;
        this.storage = storage;
        this.penjaga = penjaga;
        this.mailService = mailService;
        this.whatsAppService = whatsAppService;
        this.webUrl = webUrl;
    }

    // ------------------------------------------------------------------ daftar caang / pra ma'ruf

    public PendaftaranHasilDto daftar(JenisCalon j, PendaftaranCalonRequest req, String ip) {
        if (req == null || req.diri() == null) {
            throw salah("DATA_TIDAK_VALID", "Data pendaftaran kosong.");
        }
        penjaga.periksaKirim(ip, req.captcha(), req.situs());
        CaangRequest d = req.diri();
        List<String> galat = new ArrayList<>();
        if (d.pendidikanTerakhir() == null) {
            galat.add("Pendidikan terakhir wajib dipilih.");
        }
        if (bersih(d.namaPj()).isEmpty()) {
            galat.add("Nama PJ wajib diisi.");
        }
        List<Map<String, Object>> keluarga = keluarga(req.keluarga(), galat);
        List<Map<String, Object>> pendidikan = pendidikan(req.pendidikan(), galat);
        List<Map<String, Object>> organisasi = organisasi(req.organisasi(), galat);
        if (!galat.isEmpty()) {
            throw salah("DATA_TIDAK_VALID", "Data belum valid: " + String.join(" ", galat));
        }
        Map<String, Object> k = caangService.siapkan(j, d, 0);
        byte[] foto = FotoProfil.dariDataUrl(req.foto());

        String namaFoto = (j == JenisCalon.CAANG ? "CAANG_" : "MUHADLOROH_")
                + bersih(d.nama()).toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "")
                + "_" + LocalDateTime.now().format(STEMPEL) + ".JPG";
        String kunciFoto = folderFoto(j) + namaFoto;
        BerkasS3.simpan(storage, kunciFoto, foto, "image/jpeg");
        long id;
        try {
            Timestamp now = Timestamp.valueOf(LocalDateTime.now());
            k.put("foto", namaFoto);
            k.put("reg_date", now);
            k.put("last_updated", now);
            jdbc.update("insert into " + j.tabel + " (" + String.join(", ", k.keySet()) + ") values ("
                    + k.keySet().stream().map(x -> "?").collect(Collectors.joining(", ")) + ")", k.values().toArray());
            id = jdbc.queryForObject("select last_insert_id()", Long.class);
            sisipkan(j.riwayat("keluarga"), j.kolomId, id, keluarga);
            sisipkan(j.riwayat("pendidikan"), j.kolomId, id, pendidikan);
            sisipkan(j.riwayat("organisasi"), j.kolomId, id, organisasi);
        } catch (RuntimeException e) {
            hapusFotoAman(kunciFoto);
            throw e;
        }
        String nama = (String) k.get("nama_lengkap");
        String email = (String) k.get("email");
        String telp = (String) k.get("no_telpon");
        log.info("{} baru {} terdaftar lewat formulir publik ({})", j.label, id, ip);
        setelahCommit(() -> {
            kirimWa(telp, j == JenisCalon.CAANG ? pesanCaang(nama, email) : pesanPramaruf(nama, email));
            kirimEmail(email, j == JenisCalon.CAANG ? "Data Calon Anggota Telah Diterima" : "Data Peserta Pramaruf Telah Diterima",
                    htmlEmail(nama, j == JenisCalon.CAANG ? "CAANG (Calon Anggota)" : "Pramaruf"));
        });
        return new PendaftaranHasilDto(id, nama, email, "INIT");
    }

    // ------------------------------------------------------------------ dari pra ma'ruf

    @Transactional(readOnly = true)
    public CekPramarufDto cekPramaruf(String email, String ip) {
        penjaga.periksaCek(ip);
        Map<String, Object> m = pramarufDisetujui(email);
        boolean caang = hitung("select count(*) from t_caang where email = ?", bersih(email)) > 0;
        return new CekPramarufDto(teks(m.get("nama_lengkap")), samarkan(teks(m.get("no_telpon"))), caang);
    }

    public PendaftaranHasilDto dariPramaruf(DariPramarufRequest req, String ip) {
        if (req == null) {
            throw salah("DATA_TIDAK_VALID", "Data pendaftaran kosong.");
        }
        penjaga.periksaKirim(ip, req.captcha(), req.situs());
        Map<String, Object> m = pramarufDisetujui(req.email());
        String email = teks(m.get("email")).trim();
        if (hitung("select count(*) from t_caang where email = ?", email) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "SUDAH_CAANG",
                    "Email ini sudah terdaftar sebagai calon anggota, tidak perlu mendaftar ulang.");
        }
        String tempat = bersih(req.tempatMaruf());
        LocalDate mulai = CaangService.tanggal(req.tanggalMarufMulai());
        LocalDate selesai = CaangService.tanggal(req.tanggalMarufSelesai());
        if (!bersih(req.tanggalMarufMulai()).isEmpty() && mulai == null || !bersih(req.tanggalMarufSelesai()).isEmpty() && selesai == null) {
            throw salah("TANGGAL_TIDAK_VALID", "Tanggal ma'ruf harus berformat yyyy-MM-dd.");
        }
        LocalDate m0 = mulai != null ? mulai : CaangService.tanggal(teks(m.get("mulai")));
        LocalDate s0 = selesai != null ? selesai : CaangService.tanggal(teks(m.get("selesai")));
        if (m0 != null && s0 != null && s0.isBefore(m0)) {
            throw salah("TANGGAL_TIDAK_VALID", "Tanggal selesai ma'ruf tidak boleh sebelum tanggal mulai.");
        }
        if (tempat.length() > 100) {
            throw salah("DATA_TIDAK_VALID", "Tempat ma'ruf maksimal 100 karakter.");
        }
        long idM = ((Number) m.get("id_muhadloroh")).longValue();
        String foto = salinFoto(teks(m.get("foto")));
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        jdbc.update("""
                insert into t_caang (nama_lengkap, tempat_lahir, gol_darah, tanggal_lahir, status_merital, pekerjaan, foto, alamat,
                                     provinsi, kota, kecamatan, desa, no_telpon, no_telpon2, email, pendidikan_terakhir, reg_date,
                                     last_updated, pw, pd, pc, pj, nama_pj, status, tempat_maruf, tanggal_maruf_start, tanggal_maruf_end)
                select nama_lengkap, tempat_lahir, gol_darah, tanggal_lahir,
                       case status_merital when 'JANDA' then 'DUDA' else status_merital end, pekerjaan, ?, alamat,
                       provinsi, kota, kecamatan, desa, no_telpon, no_telpon2, trim(email), pendidikan_terakhir, ?, ?,
                       pw, pd, pc, pj, nama_pj, status, ?, ?, ?
                from t_muhadloroh where id_muhadloroh = ?""",
                foto, now, now, tempat.isEmpty() ? teks(m.get("tempat_maruf")) : tempat.toUpperCase(Locale.ROOT),
                m0 == null ? teks(m.get("mulai")) : m0.toString(), s0 == null ? teks(m.get("selesai")) : s0.toString(), idM);
        long id = jdbc.queryForObject("select last_insert_id()", Long.class);
        jdbc.update("""
                insert into t_caang_keluarga (id_caang, nama_keluarga, hubungan, jumlah_anak, alamat, keterangan, status_anggota)
                select ?, nama_keluarga, hubungan, jumlah_anak, alamat, keterangan, status_anggota
                from t_muhadloroh_keluarga where id_muhadloroh = ? and deleted_at is null""", id, idM);
        jdbc.update("""
                insert into t_caang_pendidikan (id_caang, id_master_pendidikan, instansi, jurusan, tahun_masuk, tahun_keluar, jenis_pendidikan)
                select ?, id_master_pendidikan, instansi, jurusan, tahun_masuk, tahun_keluar, jenis_pendidikan
                from t_muhadloroh_pendidikan where id_muhadloroh = ?""", id, idM);
        jdbc.update("""
                insert into t_caang_organisasi (id_caang, nama_organisasi, jabatan, tingkat, tahun_mulai, tahun_selesai, lokasi)
                select ?, nama_organisasi, jabatan, tingkat, tahun_mulai, tahun_selesai, lokasi
                from t_muhadloroh_organisasi where id_muhadloroh = ? and deleted_at is null""", id, idM);
        String nama = teks(m.get("nama_lengkap"));
        String telp = teks(m.get("no_telpon"));
        log.info("Pra ma'ruf {} mendaftar caang {} ({})", idM, id, ip);
        setelahCommit(() -> {
            kirimWa(telp, pesanCaangDariPramaruf(nama));
            kirimEmail(email, "Data Calon Anggota Telah Diterima", htmlEmail(nama, "CAANG (Calon Anggota)"));
        });
        return new PendaftaranHasilDto(id, nama, email, teks(m.get("status")));
    }

    private Map<String, Object> pramarufDisetujui(String email) {
        String e = bersih(email);
        if (e.isEmpty() || !EMAIL.matcher(e).matches()) {
            throw salah("EMAIL_TIDAK_VALID", "Masukkan email yang valid.");
        }
        List<Map<String, Object>> r = jdbc.queryForList("""
                select id_muhadloroh, nama_lengkap, email, no_telpon, foto, status, tempat_maruf,
                       cast(tanggal_maruf_start as char) mulai, cast(tanggal_maruf_end as char) selesai
                from t_muhadloroh where trim(email) = ? and status = 'APPROVED_BY_PP' and deleted_at is null
                order by id_muhadloroh desc limit 1""", e);
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "PRAMARUF_TIDAK_ADA",
                    "Email belum terdaftar sebagai peserta pra ma'ruf yang sudah disetujui PP. Silakan pilih \"Belum\" "
                            + "lalu isi formulir pendaftaran calon anggota secara lengkap.");
        }
        return r.getFirst();
    }

    /** Salin foto pra ma'ruf ke folder caang; bila gagal, pakai foto default. */
    private String salinFoto(String foto) {
        if (foto == null || foto.isBlank() || foto.equals("default.png")) {
            return "default.png";
        }
        try {
            BerkasS3.simpan(storage, folderFoto(JenisCalon.CAANG) + foto,
                    BerkasS3.ambil(storage, folderFoto(JenisCalon.MUHADLOROH) + foto), BerkasS3.tipeKonten(foto));
            return foto;
        } catch (Exception e) {
            log.warn("Foto pra ma'ruf {} gagal disalin ke caang: {}", foto, e.getMessage());
            return "default.png";
        }
    }

    // ------------------------------------------------------------------ validasi riwayat

    static List<Map<String, Object>> keluarga(List<PendaftaranCalonRequest.Keluarga> l, List<String> galat) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (l == null || l.isEmpty()) {
            galat.add("Data keluarga minimal 1 baris.");
            return out;
        }
        for (int i = 0; i < l.size(); i++) {
            var x = l.get(i);
            String n = "Keluarga baris " + (i + 1) + ": ";
            String nama = bersih(x.nama());
            String hub = kapital(x.hubungan());
            String status = switch (bersih(x.statusAnggota()).toLowerCase(Locale.ROOT)) {
                case "anggota" -> "Anggota";
                case "bukan anggota" -> "Bukan Anggota";
                default -> null;
            };
            if (nama.isEmpty() || nama.length() > 70) {
                galat.add(n + "nama wajib diisi (maks. 70 karakter).");
            }
            if (!HUBUNGAN.contains(hub)) {
                galat.add(n + "hubungan harus Ayah, Ibu, Istri, Suami, atau Anak.");
            }
            if (status == null) {
                galat.add(n + "status keanggotaan harus Anggota atau Bukan Anggota.");
            }
            if (x.jumlahAnak() != null && (x.jumlahAnak() < 0 || x.jumlahAnak() > 30)) {
                galat.add(n + "jumlah anak tidak valid.");
            }
            if (bersih(x.keterangan()).length() > 50) {
                galat.add(n + "keterangan maks. 50 karakter.");
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("nama_keluarga", nama);
            m.put("hubungan", hub);
            m.put("jumlah_anak", x.jumlahAnak());
            m.put("alamat", kosongNull(x.alamat()));
            m.put("keterangan", kosongNull(x.keterangan()));
            m.put("status_anggota", status);
            out.add(m);
        }
        return out;
    }

    List<Map<String, Object>> pendidikan(List<PendaftaranCalonRequest.Pendidikan> l, List<String> galat) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (l == null || l.isEmpty()) {
            galat.add("Riwayat pendidikan minimal 1 baris.");
            return out;
        }
        int tahunIni = LocalDate.now().getYear();
        for (int i = 0; i < l.size(); i++) {
            var x = l.get(i);
            String n = "Pendidikan baris " + (i + 1) + ": ";
            if (x.idMasterPendidikan() == null
                    || hitung("select count(*) from t_master_pendidikan where id_tingkat_pendidikan = ?", x.idMasterPendidikan()) == 0) {
                galat.add(n + "jenjang pendidikan tidak dikenal.");
            }
            String instansi = bersih(x.instansi());
            if (instansi.isEmpty() || instansi.length() > 100) {
                galat.add(n + "nama instansi wajib diisi (maks. 100 karakter).");
            }
            if (bersih(x.jurusan()).length() > 100) {
                galat.add(n + "jurusan maks. 100 karakter.");
            }
            if (!tahunSah(x.tahunMasuk(), tahunIni) || !tahunSah(x.tahunKeluar(), tahunIni + 10)
                    || x.tahunKeluar() < x.tahunMasuk()) {
                galat.add(n + "tahun masuk/keluar tidak valid.");
            }
            String jenis = bersih(x.jenis()).isEmpty() ? "Formal" : kapital(x.jenis()).replace("Non formal", "Non Formal");
            if (!jenis.equals("Formal") && !jenis.equals("Non Formal")) {
                galat.add(n + "jenis pendidikan harus Formal atau Non Formal.");
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id_master_pendidikan", x.idMasterPendidikan());
            m.put("instansi", instansi);
            m.put("jurusan", kosongNull(x.jurusan()));
            m.put("tahun_masuk", x.tahunMasuk());
            m.put("tahun_keluar", x.tahunKeluar());
            m.put("jenis_pendidikan", jenis);
            out.add(m);
        }
        return out;
    }

    static List<Map<String, Object>> organisasi(List<PendaftaranCalonRequest.Organisasi> l, List<String> galat) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (l == null) {
            return out;
        }
        int tahunIni = LocalDate.now().getYear();
        for (int i = 0; i < l.size(); i++) {
            var x = l.get(i);
            String n = "Organisasi baris " + (i + 1) + ": ";
            String nama = bersih(x.nama());
            String lokasi = bersih(x.lokasi());
            if (nama.isEmpty() || nama.length() > 100) {
                galat.add(n + "nama organisasi wajib diisi (maks. 100 karakter).");
            }
            if (lokasi.isEmpty() || lokasi.length() > 100) {
                galat.add(n + "lokasi wajib diisi (maks. 100 karakter).");
            }
            if (bersih(x.jabatan()).length() > 50 || bersih(x.tingkat()).length() > 20) {
                galat.add(n + "jabatan maks. 50 dan tingkat maks. 20 karakter.");
            }
            if (x.tahunMulai() != null && !tahunSah(x.tahunMulai(), tahunIni)
                    || x.tahunSelesai() != null && (!tahunSah(x.tahunSelesai(), tahunIni + 10)
                    || x.tahunMulai() != null && x.tahunSelesai() < x.tahunMulai())) {
                galat.add(n + "tahun mulai/selesai tidak valid.");
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("nama_organisasi", nama);
            m.put("jabatan", kosongNull(x.jabatan()));
            m.put("tingkat", kosongNull(x.tingkat()));
            m.put("tahun_mulai", x.tahunMulai());
            m.put("tahun_selesai", x.tahunSelesai());
            m.put("lokasi", lokasi);
            out.add(m);
        }
        return out;
    }

    private void sisipkan(String tabel, String kolomId, long id, List<Map<String, Object>> baris) {
        for (Map<String, Object> m : baris) {
            List<Object> isi = new ArrayList<>();
            isi.add(id);
            isi.addAll(m.values());
            jdbc.update("insert into " + tabel + " (" + kolomId + ", " + String.join(", ", m.keySet()) + ") values (?"
                    + ", ?".repeat(m.size()) + ")", isi.toArray());
        }
    }

    // ------------------------------------------------------------------ notifikasi (teks aplikasi lama)

    String pesanCaang(String nama, String email) {
        return "_Bismillahirrahmaanirrahiim_,\nAhlan wa sahlan ukhti *" + nama + " | " + email + "*, Anti telah terdaftar sebagai "
                + "Calon Anggota (CAANG) Pemudi PERSIS pada Sistem Annisa Online. Kami tunggu Jihad Anti di Pemudi Persis.\n\n"
                + "Admin Annisa Online\n\n*SISTEM INFORMASI ADMINISTRASI PEMUDI PERSIS*\n\n" + webUrl;
    }

    String pesanPramaruf(String nama, String email) {
        return "_Bismillahirrahmaanirrahiim_,\nAhlan wa sahlan ukhti *" + nama + " | " + email + "*, Anti telah terdaftar sebagai "
                + "Calon Peserta Pra-MARUF Pemudi PERSIS pada Sistem Annisa Online.\n\nAdmin Annisa Online\n\n"
                + "*SISTEM INFORMASI ADMINISTRASI PEMUDI PERSIS*\n\n" + webUrl;
    }

    String pesanCaangDariPramaruf(String nama) {
        return "Bismillahirrohmanirrohim, Ahlan wa sahlan bi washiyyati rosulillah ukhti " + nama + ". Syukron Katsiron Anti telah "
                + "input data CAANG (Calon Anggota). Kami tunggu Jihad Anti di Pemudi Persis.\nAdmin PP. Pemudi Persis "
                + "Sebaik-baik perhiasan dunia adalah isteri yang shalihah\n\nDizkro:\n\nJoin telegram group --> "
                + "https://t.me/channelpemudipersis jika mengalami kendala\n\nAdmin Annisa Online\n\n"
                + "*SISTEM INFORMASI ADMINISTRASI PEMUDI PERSIS*\n\n" + webUrl;
    }

    static String htmlEmail(String nama, String data) {
        return AjuanService.bingkai("<p>Bismillahirrohmanirrohim,</p><p>Ahlan wa sahlan bi washiyyati rosulillah teh <b>"
                + html(nama) + "</b>. Syukron Katsiron Anti telah input data " + data + ". Kami tunggu Jihad Anti di Pemudi PERSIS.</p>"
                + "<p>Admin PP. Pemudi PERSIS<br>خَيْرُمَتَاعِ الدُّنْيَا الْمَرْاءَةُ الصَّالِحَةُ</p>"
                + "<p>Dizkro:<br>Join telegram group &rarr; <a href=\"https://t.me/csannisaonline\">t.me/csannisaonline</a> jika mengalami kendala<br>"
                + "Join telegram group &rarr; <a href=\"https://t.me/kominfopemudipersis\">t.me/kominfopemudipersis</a><br>"
                + "Playlist video tutorial Annisa Online &rarr; <a href=\"https://www.youtube.com/playlist?list=PLyyNZDxI4KezJiXmEJ12823pQH524Fa24\">YouTube</a></p>");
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

    private void kirimEmail(String email, String subjek, String html) {
        try {
            mailService.sendHtmlEmail(email.trim(), subjek, html);
        } catch (Exception e) {
            log.error("Email pendaftaran gagal: {}", e.getMessage());
        }
    }

    // ------------------------------------------------------------------ bantuan

    static String folderFoto(JenisCalon j) {
        return j == JenisCalon.CAANG ? "images/caang/" : "images/muhadoroh/";
    }

    /** 081234567881 → 0812****7881. */
    static String samarkan(String telp) {
        String t = bersih(telp);
        if (t.length() <= 6) {
            return "****";
        }
        return t.substring(0, 4) + "*".repeat(t.length() - 8 > 0 ? t.length() - 8 : 2) + t.substring(t.length() - 4);
    }

    private void hapusFotoAman(String kunci) {
        try {
            BerkasS3.hapus(storage, kunci);
        } catch (Exception e) {
            log.warn("Foto {} gagal dibersihkan: {}", kunci, e.getMessage());
        }
    }

    private int hitung(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    private static boolean tahunSah(Integer t, int maks) {
        return t != null && t >= 1940 && t <= maks;
    }

    private static String kapital(String s) {
        String v = bersih(s).toLowerCase(Locale.ROOT);
        return v.isEmpty() ? v : Character.toUpperCase(v.charAt(0)) + v.substring(1);
    }

    private static Object kosongNull(String s) {
        String v = bersih(s);
        return v.isEmpty() ? null : v;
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
}

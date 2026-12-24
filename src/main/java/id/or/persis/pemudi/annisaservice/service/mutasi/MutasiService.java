package id.or.persis.pemudi.annisaservice.service.mutasi;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.mutasi.MutasiDto;
import id.or.persis.pemudi.annisaservice.dto.mutasi.MutasiRequest;
import id.or.persis.pemudi.annisaservice.dto.mutasi.UbahMutasiRequest;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.service.ajuan.AjuanService;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import id.or.persis.pemudi.annisaservice.service.auth.CakupanResolver;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.52
 */

/**
 * Mutasi anggota antar-PC. Mencatat mutasi langsung memindahkan PC anggota (PD & PW ikut PC tujuan, PJ
 * dikosongkan). Menghapus mutasi terakhir mengembalikan anggota ke PC asal bila PC-nya belum berubah lagi.
 * Pengguna hanya melihat/mengelola mutasi yang PC asal atau tujuannya berada dalam cakupannya.
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class MutasiService {

    static final String IZIN_BACA = "mutasi.read";
    static final String IZIN_TAMBAH = "mutasi.create";
    static final String IZIN_HAPUS = "mutasi.delete";
    static final String IZIN_UBAH = "mutasi.update";
    static final String FOLDER_DOKUMEN = "mutasi/";
    static final long MAKS_DOKUMEN = 5L * 1024 * 1024;

    private static final String PILIH = "select m.id_mutasi, a.npa, a.nama_lengkap, m.asal, pa.nama_pc as nama_asal, m.tujuan, "
            + "pt.nama_pc as nama_tujuan, m.tanggal_mutasi, m.path_s3, a.foto from t_anggota_mutasi m "
            + "join t_anggota a on a.id_anggota = m.id_anggota "
            + "left join t_pc pa on pa.kd_pc = m.asal left join t_pd da on da.kd_pd = pa.kd_pd "
            + "left join t_pc pt on pt.kd_pc = m.tujuan left join t_pd dt on dt.kd_pd = pt.kd_pd "
            + "where m.deleted_at is null";

    private static final RowMapper<MutasiDto> BARIS = (rs, i) -> {
        Timestamp t = rs.getTimestamp("tanggal_mutasi");
        return new MutasiDto(rs.getLong("id_mutasi"), rs.getString("npa"), rs.getString("nama_lengkap"),
                rs.getString("asal"), rs.getString("nama_asal"), rs.getString("tujuan"), rs.getString("nama_tujuan"),
                t == null ? null : t.toLocalDateTime().withSecond(0).withNano(0).toString(),
                rs.getString("path_s3") != null && !rs.getString("path_s3").isBlank(), rs.getString("foto"),
                rs.getString("path_s3") == null || rs.getString("path_s3").isBlank() ? null : rs.getString("path_s3"));
    };

    private final JdbcTemplate jdbc;
    private final AnggotaRepository anggotaRepository;
    private final CakupanAnggota cakupanAnggota;
    private final StorageService storage;
    private final MailService mailService;
    private final WhatsAppService whatsAppService;

    @Transactional(readOnly = true)
    public Page<MutasiDto> daftar(Jwt jwt, String npa, String asal, String tujuan, Pageable pageable) {
        Akses.wajib(jwt, IZIN_BACA);
        StringBuilder where = new StringBuilder();
        List<Object> isi = new ArrayList<>();
        cakupanSql(cakupanAnggota.dari(jwt), jwt, where, isi);
        if (npa != null && !npa.isBlank()) {
            where.append(" and a.npa like ?");
            isi.add(npa.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
        }
        if (asal != null && !asal.isBlank()) {
            where.append(" and m.asal = ?");
            isi.add(asal.trim());
        }
        if (tujuan != null && !tujuan.isBlank()) {
            where.append(" and m.tujuan = ?");
            isi.add(tujuan.trim());
        }
        Long total = jdbc.queryForObject("select count(*) from (" + PILIH + where + ") x", Long.class, isi.toArray());
        List<Object> halaman = new ArrayList<>(isi);
        halaman.add(pageable.getPageSize());
        halaman.add(pageable.getOffset());
        List<MutasiDto> isiHalaman = jdbc.query(PILIH + where + " order by m.tanggal_mutasi desc, m.id_mutasi desc limit ? offset ?",
                BARIS, halaman.toArray());
        return new PageImpl<>(isiHalaman, pageable, total == null ? 0 : total);
    }

    public MutasiDto tambah(Jwt jwt, MutasiRequest req) {
        Akses.wajib(jwt, IZIN_TAMBAH);
        Anggota a = anggotaRepository.findByNpaAndDeletedAtIsNull(req.npa().trim())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ANGGOTA_NOT_FOUND", "Data anggota tidak ditemukan."));
        CakupanAnggota.wajibMencakup(cakupanAnggota.dari(jwt), a);
        String asal = a.getPc() == null ? null : a.getPc().getKdPc();
        if (asal == null || asal.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PC_ASAL_KOSONG", "Anggota belum memiliki PC asal.");
        }
        String tujuan = req.tujuan().trim();
        if (tujuan.equalsIgnoreCase(asal)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PC_SAMA", "PC tujuan sama dengan PC asal.");
        }
        Integer ada = jdbc.queryForObject("select count(*) from t_pc where kd_pc = ?", Integer.class, tujuan);
        if (ada == null || ada == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PC_TIDAK_ADA", "PC tujuan tidak ditemukan: " + tujuan);
        }
        LocalDateTime tanggal = tanggal(req.tanggal());
        KeyHolder key = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "insert into t_anggota_mutasi (id_anggota, asal, tujuan, tanggal_mutasi) values (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, a.getId());
            ps.setString(2, asal);
            ps.setString(3, tujuan);
            ps.setTimestamp(4, Timestamp.valueOf(tanggal));
            return ps;
        }, key);
        pindahkan(a.getId(), tujuan, jwt.getSubject());
        long id = Objects.requireNonNull(key.getKey(), "id mutasi").longValue();
        MutasiDto hasil = satu(id);
        kirimSetelahCommit(a.getEmail(), a.getNoTelpon(), hasil);
        return hasil;
    }

    /**
     * Ubah PC tujuan & tanggal. Bila ini mutasi terakhir anggota dan anggota masih di PC tujuan lama, anggota ikut
     * dipindah ke PC tujuan baru. Tidak mengirim notifikasi (sama dengan Laravel).
     */
    public MutasiDto ubah(Jwt jwt, long id, UbahMutasiRequest req) {
        Akses.wajib(jwt, IZIN_UBAH);
        String[] m = barisMutasi(id);
        String idAnggota = m[0];
        String asal = m[1];
        String tujuanLama = m[2];
        String pcSekarang = m[3];
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        wajibCakupan(c, asal, tujuanLama);
        String tujuan = req.tujuan().trim();
        if (tujuan.equalsIgnoreCase(asal)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PC_SAMA", "PC tujuan sama dengan PC asal.");
        }
        if (hitung("select count(*) from t_pc where kd_pc = ?", tujuan) == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PC_TIDAK_ADA", "PC tujuan tidak ditemukan: " + tujuan);
        }
        if (!pcDalamCakupan(c, asal) && !pcDalamCakupan(c, tujuan)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "DI_LUAR_CAKUPAN", CakupanAnggota.PESAN_DI_LUAR);
        }
        Long terakhir = mutasiTerakhir(idAnggota);
        jdbc.update("update t_anggota_mutasi set tujuan = ?, tanggal_mutasi = ? where id_mutasi = ?",
                tujuan, Timestamp.valueOf(tanggal(req.tanggal())), id);
        if (Objects.equals(terakhir, id) && Objects.equals(pcSekarang, tujuanLama) && !tujuan.equals(tujuanLama)) {
            pindahkan(idAnggota, tujuan, jwt.getSubject());
        }
        log.info("Mutasi {} diubah oleh {}", id, jwt.getSubject());
        return satu(id);
    }

    /** Unggah/ganti surat mutasi (pdf/doc/docx ≤ 5 MB) ke S3 mutasi/; dokumen lama dihapus setelah yang baru tersimpan. */
    public MutasiDto unggahDokumen(Jwt jwt, long id, MultipartFile file) {
        Akses.wajib(jwt, IZIN_UBAH);
        String[] m = barisMutasi(id);
        wajibCakupan(cakupanAnggota.dari(jwt), m[1], m[2]);
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "DOKUMEN_WAJIB", "Pilih dokumen surat mutasi.");
        }
        if (file.getSize() > MAKS_DOKUMEN) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "DOKUMEN_TERLALU_BESAR", "Ukuran dokumen maksimal 5 MB.");
        }
        byte[] isi;
        try {
            isi = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "DOKUMEN_TIDAK_VALID", "Dokumen tidak dapat dibaca.");
        }
        String ext = jenisDokumen(file.getOriginalFilename(), isi);
        String nama = namaDokumen(m[4], LocalDateTime.now(), ext);
        BerkasS3.simpan(storage, FOLDER_DOKUMEN + nama, isi, tipeDokumen(ext));
        String lama = m[5];
        jdbc.update("update t_anggota_mutasi set path_s3 = ? where id_mutasi = ?", nama, id);
        if (lama != null && !lama.isBlank() && !lama.equals(nama) && !lama.contains("/") && !lama.contains("..")) {
            try {
                BerkasS3.hapus(storage, FOLDER_DOKUMEN + lama);
            } catch (BusinessException e) {
                log.warn("Dokumen mutasi lama {} gagal dihapus: {}", lama, e.getMessage());
            }
        }
        log.info("Dokumen mutasi {} diunggah oleh {}", id, jwt.getSubject());
        return satu(id);
    }

    @Transactional(readOnly = true)
    public BerkasS3.Unduhan unduhDokumen(Jwt jwt, long id) {
        Akses.wajib(jwt, IZIN_BACA);
        String[] m = barisMutasi(id);
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        boolean milik = jwt.getSubject() != null && jwt.getSubject().equals(m[6]);
        if (!milik) {
            wajibCakupan(c, m[1], m[2]);
        }
        String nama = m[5];
        if (nama == null || nama.isBlank() || nama.contains("/") || nama.contains("..")) {
            throw BerkasS3.tidakAda();
        }
        return new BerkasS3.Unduhan(nama, BerkasS3.tipeKonten(nama), BerkasS3.ambil(storage, FOLDER_DOKUMEN + nama));
    }

    public void hapus(Jwt jwt, long id) {
        Akses.wajib(jwt, IZIN_HAPUS);
        List<String[]> r = jdbc.query("select m.id_anggota, m.asal, m.tujuan, a.pc from t_anggota_mutasi m "
                        + "join t_anggota a on a.id_anggota = m.id_anggota where m.id_mutasi = ? and m.deleted_at is null",
                (rs, i) -> new String[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)}, id);
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "MUTASI_NOT_FOUND", "Data mutasi tidak ditemukan.");
        }
        String idAnggota = r.getFirst()[0];
        String asal = r.getFirst()[1];
        String tujuan = r.getFirst()[2];
        String pcSekarang = r.getFirst()[3];
        CakupanWilayah c = cakupanAnggota.dari(jwt);
        if (!pcDalamCakupan(c, asal) && !pcDalamCakupan(c, tujuan)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "DI_LUAR_CAKUPAN", CakupanAnggota.PESAN_DI_LUAR);
        }
        Long terakhir = jdbc.queryForObject("select id_mutasi from t_anggota_mutasi where id_anggota = ? and deleted_at is null "
                + "order by tanggal_mutasi desc, id_mutasi desc limit 1", Long.class, idAnggota);
        jdbc.update("update t_anggota_mutasi set deleted_at = ? where id_mutasi = ?", Timestamp.valueOf(LocalDateTime.now()), id);
        if (Objects.equals(terakhir, id) && Objects.equals(pcSekarang, tujuan) && asal != null) {
            pindahkan(idAnggota, asal, jwt.getSubject());
        }
    }

    // ------------------------------------------------------------------ bantuan

    /** id_anggota, asal, tujuan, pc anggota sekarang, nama anggota, path_s3, npa. */
    private String[] barisMutasi(long id) {
        List<String[]> r = jdbc.query("select m.id_anggota, m.asal, m.tujuan, a.pc, a.nama_lengkap, m.path_s3, a.npa "
                        + "from t_anggota_mutasi m join t_anggota a on a.id_anggota = m.id_anggota "
                        + "where m.id_mutasi = ? and m.deleted_at is null",
                (rs, i) -> new String[]{rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                        rs.getString(6), rs.getString(7)}, id);
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "MUTASI_NOT_FOUND", "Data mutasi tidak ditemukan.");
        }
        return r.getFirst();
    }

    private void wajibCakupan(CakupanWilayah c, String asal, String tujuan) {
        if (!pcDalamCakupan(c, asal) && !pcDalamCakupan(c, tujuan)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "DI_LUAR_CAKUPAN", CakupanAnggota.PESAN_DI_LUAR);
        }
    }

    private Long mutasiTerakhir(String idAnggota) {
        return jdbc.queryForObject("select id_mutasi from t_anggota_mutasi where id_anggota = ? and deleted_at is null "
                + "order by tanggal_mutasi desc, id_mutasi desc limit 1", Long.class, idAnggota);
    }

    /** pdf / doc / docx, dicek dari ekstensi dan tanda tangan berkas. */
    static String jenisDokumen(String namaAsli, byte[] isi) {
        String n = namaAsli == null ? "" : namaAsli.toLowerCase(Locale.ROOT);
        String ext = n.contains(".") ? n.substring(n.lastIndexOf('.') + 1) : "";
        boolean cocok = switch (ext) {
            case "pdf" -> awalan(isi, 0x25, 0x50, 0x44, 0x46);
            case "docx" -> awalan(isi, 0x50, 0x4B, 0x03, 0x04);
            case "doc" -> awalan(isi, 0xD0, 0xCF, 0x11, 0xE0);
            default -> false;
        };
        if (!cocok) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "DOKUMEN_TIDAK_VALID", "Dokumen harus berupa PDF, DOC, atau DOCX.");
        }
        return ext;
    }

    private static boolean awalan(byte[] isi, int... b) {
        if (isi == null || isi.length < b.length) {
            return false;
        }
        for (int i = 0; i < b.length; i++) {
            if ((isi[i] & 0xFF) != b[i]) {
                return false;
            }
        }
        return true;
    }

    static String tipeDokumen(String ext) {
        return switch (ext) {
            case "pdf" -> "application/pdf";
            case "doc" -> "application/msword";
            default -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        };
    }

    /** Seperti Laravel: NAMA_ANGGOTA_25DEC2026_061600.pdf. */
    static String namaDokumen(String nama, LocalDateTime w, String ext) {
        String n = (nama == null || nama.isBlank() ? "UNKNOWN" : nama).toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9_-]", "_");
        if (n.length() > 60) {
            n = n.substring(0, 60);
        }
        return n + "_" + w.format(DateTimeFormatter.ofPattern("dd", Locale.ENGLISH))
                + w.format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)).toUpperCase(Locale.ROOT)
                + w.format(DateTimeFormatter.ofPattern("yyyy_HHmmss", Locale.ENGLISH)) + "." + ext;
    }

    /** Email + WhatsApp pemberitahuan mutasi setelah commit; kegagalan hanya dicatat. */
    private void kirimSetelahCommit(String email, String telp, MutasiDto m) {
        Runnable kirim = () -> kirimNotifikasi(email, telp, m);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    kirim.run();
                }
            });
        } else {
            kirim.run();
        }
    }

    void kirimNotifikasi(String email, String telp, MutasiDto m) {
        String asal = pc(m.asal(), m.namaAsal());
        String tujuan = pc(m.tujuan(), m.namaTujuan());
        String tgl = tampilTanggal(m.tanggal());
        if (email != null && !email.isBlank()) {
            try {
                mailService.sendHtmlEmail(email.trim(), "Pemberitahuan Mutasi Keanggotaan — Pemudi Persis",
                        AjuanService.bingkai(htmlEmail(m.nama(), m.npa(), asal, tujuan, tgl)));
            } catch (Exception e) {
                log.error("Email mutasi {} gagal: {}", m.id(), e.getMessage());
            }
        }
        if (telp != null && !telp.isBlank()) {
            try {
                whatsAppService.sendWelcomeNotification(telp, pesanWa(m.nama(), m.npa(), asal, tujuan, tgl));
            } catch (Exception e) {
                log.error("WhatsApp mutasi {} gagal: {}", m.id(), e.getMessage());
            }
        }
    }

    private static String pc(String kode, String nama) {
        return nama == null || nama.isBlank() ? kode : kode + " - " + nama;
    }

    /** yyyy-MM-ddTHH:mm → dd-MM-yyyy HH:mm (seperti Laravel). */
    static String tampilTanggal(String iso) {
        if (iso == null) {
            return "-";
        }
        try {
            return LocalDateTime.parse(iso).format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
        } catch (DateTimeParseException e) {
            return iso;
        }
    }

    static String htmlEmail(String nama, String npa, String asal, String tujuan, String tgl) {
        return "<p>Bismillahirrahmanirrahim,</p><p>Assalamu'alaikum warahmatullahi wabarakatuh.</p>"
                + "<p>Anti <b>" + html(nama) + "</b> (NPA <b>" + html(npa) + "</b>), mutasi keanggotaan Anti telah tercatat di Annisa Online:</p>"
                + "<table cellpadding=\"4\"><tr><td>PC Asal</td><td><b>" + html(asal) + "</b></td></tr>"
                + "<tr><td>PC Tujuan</td><td><b>" + html(tujuan) + "</b></td></tr>"
                + "<tr><td>Tanggal</td><td><b>" + html(tgl) + "</b></td></tr></table>"
                + "<p>Semoga Allah Subhanahu wa Ta'ala memudahkan langkah Anti dan menjadikan perpindahan ini jalan kebaikan dan khidmah dakwah di lingkungan baru.</p>"
                + "<p>Selamat menyambung khidmah bersama PC tujuan. Barakallahu fiiki.</p>";
    }

    static String pesanWa(String nama, String npa, String asal, String tujuan, String tgl) {
        return "_Bismillahirrahmanirrahim_\n_Assalamu'alaikum warahmatullahi wabarakatuh_\n\n"
                + "🌸 *Pemberitahuan Mutasi Keanggotaan* 🌸\n\n"
                + "Anti *" + nama + "* | NPA *" + npa + "*\n\n"
                + "Dengan mengucap _Bismillah_, mutasi keanggotaan Anti telah tercatat di Annisa Online:\n\n"
                + "📍 *PC Asal:* " + asal + "\n🎯 *PC Tujuan:* " + tujuan + "\n📅 *Tanggal:* " + tgl + "\n\n"
                + "Semoga Allah _Subhanahu wa Ta'ala_ memudahkan langkah Anti, melapangkan dada, dan menjadikan perpindahan ini "
                + "sebagai jalan kebaikan dan khidmah dakwah di lingkungan baru.\n\n"
                + "_\"Wa man yattaqillaha yaj'al lahu makhrajaa, wa yarzuqhu min haitsu laa yahtasib.\"_\n(QS. At-Talaq: 2-3)\n\n"
                + "Selamat menyambung khidmah bersama PC tujuan.\n_Barakallahu fiiki — Jazakumullahu khairan katsiran._\n\n"
                + "Admin AnnisaOnline\n*Bidang Administrasi PP. Pemudi Persis*\n_\"Ana Muslimun Qabla Kulli Syain\"_";
    }

    private static String html(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private MutasiDto satu(long id) {
        return jdbc.query(PILIH + " and m.id_mutasi = ?", BARIS, id).stream().findFirst()
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "MUTASI_NOT_FOUND", "Data mutasi tidak ditemukan."));
    }

    /** Pindahkan anggota ke PC {@code kdPc}; PD & PW diturunkan dari master, PJ dikosongkan. */
    private void pindahkan(String idAnggota, String kdPc, String oleh) {
        jdbc.update("update t_anggota a join t_pc c on c.kd_pc = ? join t_pd d on d.kd_pd = c.kd_pd "
                + "set a.pc = c.kd_pc, a.pd = d.kd_pd, a.pw = d.kd_pw, a.pj = null, a.updated_by = ?, a.last_updated = ? "
                + "where a.id_anggota = ?", kdPc, oleh, Timestamp.valueOf(LocalDateTime.now()), idAnggota);
    }

    private boolean pcDalamCakupan(CakupanWilayah c, String kdPc) {
        if (kdPc == null) {
            return false;
        }
        String t = c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        return switch (t) {
            case CakupanResolver.PP -> true;
            case CakupanResolver.PW -> isi(c.getPw()) && hitung("select count(*) from t_pc c join t_pd d on d.kd_pd = c.kd_pd "
                    + "where c.kd_pc = ? and d.kd_pw = ?", kdPc, c.getPw()) > 0;
            case CakupanResolver.PD -> isi(c.getPd()) && hitung("select count(*) from t_pc where kd_pc = ? and kd_pd = ?",
                    kdPc, c.getPd()) > 0;
            case CakupanResolver.PC -> isi(c.getPc()) && c.getPc().equals(kdPc);
            default -> false;
        };
    }

    private int hitung(String sql, Object... isi) {
        Integer n = jdbc.queryForObject(sql, Integer.class, isi);
        return n == null ? 0 : n;
    }

    /** Filter SQL: mutasi yang PC asal atau tujuannya dalam cakupan; tingkat PJ/anggota hanya melihat miliknya. */
    static void cakupanSql(CakupanWilayah c, Jwt jwt, StringBuilder where, List<Object> isi) {
        String t = c == null || c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        switch (t) {
            case CakupanResolver.PP -> {
            }
            case CakupanResolver.PW -> {
                where.append(" and (da.kd_pw = ? or dt.kd_pw = ?)");
                isi.add(kode(c.getPw()));
                isi.add(kode(c.getPw()));
            }
            case CakupanResolver.PD -> {
                where.append(" and (pa.kd_pd = ? or pt.kd_pd = ?)");
                isi.add(kode(c.getPd()));
                isi.add(kode(c.getPd()));
            }
            case CakupanResolver.PC -> {
                where.append(" and (m.asal = ? or m.tujuan = ?)");
                isi.add(kode(c.getPc()));
                isi.add(kode(c.getPc()));
            }
            default -> {
                where.append(" and a.npa = ?");
                isi.add(jwt.getSubject());
            }
        }
    }

    /** Kode kosong tidak boleh mencocokkan apa pun. */
    private static String kode(String s) {
        return isi(s) ? s : "\u0000";
    }

    private static boolean isi(String s) {
        return s != null && !s.isBlank();
    }

    static LocalDateTime tanggal(String s) {
        String v = s.trim();
        try {
            return v.length() <= 10 ? LocalDate.parse(v).atStartOfDay() : LocalDateTime.parse(v.length() > 16 ? v.substring(0, 16) : v);
        } catch (DateTimeParseException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "TANGGAL_TIDAK_VALID",
                    "Tanggal mutasi harus yyyy-MM-dd atau yyyy-MM-ddTHH:mm.");
        }
    }
}

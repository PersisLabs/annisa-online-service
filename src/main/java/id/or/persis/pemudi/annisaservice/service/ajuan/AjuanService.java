package id.or.persis.pemudi.annisaservice.service.ajuan;

import id.or.persis.pemudi.annisaservice.dto.ajuan.AjuanDto;
import id.or.persis.pemudi.annisaservice.dto.ajuan.SetujuiAjuanDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 05.23
 */

/**
 * Konfirmasi ajuan rekap caang & heregistrasi oleh PP, seperti RegistrasiController/HerRegistrasiController lama.
 * Berkas (Excel & bukti transfer) disimpan di S3; BE mengunduhkannya untuk admin.
 */
@Log4j2
@Service
@Transactional
@RequiredArgsConstructor
public class AjuanService {

    static final String SUBMITTED = "SUBMITTED";
    static final String APPROVED = "APPROVED";
    static final String REJECTED = "REJECTED";
    static final String BERKAS_EXCEL = "excel";
    static final String BERKAS_FOTO = "foto";

    private final JdbcTemplate jdbc;
    private final StorageService storage;
    private final MailService mail;

    /** Berkas terunduh beserta nama & tipe kontennya. */
    public record Unduhan(String nama, String tipe, byte[] isi) {
    }

    // ------------------------------------------------------------------ baca

    @Transactional(readOnly = true)
    public List<AjuanDto> daftar(Jwt jwt, JenisAjuan j) {
        Akses.wajib(jwt, j.izin("read"));
        Map<Long, List<AjuanDto.Berkas>> berkas = jdbc.queryForList(
                        "select id, " + j.kolomInduk + " induk, filetype, path from " + j.tabelBerkas + " order by id").stream()
                .collect(Collectors.groupingBy(r -> ((Number) r.get("induk")).longValue(),
                        Collectors.mapping(r -> new AjuanDto.Berkas(String.valueOf(r.get("id")),
                                "excel".equals(teks(r.get("filetype"))) ? "excel" : "image", teks(r.get("path"))), Collectors.toList())));
        String jumlah = j.rekap() ? "r.jumlah, cast(r.tanggal_maruf as char) tanggal_maruf" : "null jumlah, null tanggal_maruf";
        return jdbc.queryForList("""
                        select r.id, r.npa, r.name, r.email, r.phone_number, %s, cast(r.created_at as char) dibuat, r.status,
                               r.path_excel, r.path_image, a.nama_lengkap, a.pw, w.nama_pw, a.pd, d.nama_pd, a.pc, c.nama_pc
                        from %s r
                                 left join t_anggota a on a.npa = r.npa and a.deleted_at is null
                                 left join t_pw w on w.kd_pw = a.pw
                                 left join t_pd d on d.kd_pd = a.pd
                                 left join t_pc c on c.kd_pc = a.pc
                        where r.deleted_at is null
                        order by r.created_at desc, r.id desc""".formatted(jumlah, j.tabel)).stream()
                .map(r -> dto(r, berkas.getOrDefault(((Number) r.get("id")).longValue(), List.of()))).toList();
    }

    static AjuanDto dto(Map<String, Object> r, List<AjuanDto.Berkas> berkasTabel) {
        List<AjuanDto.Berkas> berkas = new ArrayList<>();
        if (teks(r.get("path_excel")) != null) {
            berkas.add(new AjuanDto.Berkas(BERKAS_EXCEL, "excel", teks(r.get("path_excel"))));
        }
        if (teks(r.get("path_image")) != null) {
            berkas.add(new AjuanDto.Berkas(BERKAS_FOTO, "image", teks(r.get("path_image"))));
        }
        berkas.addAll(berkasTabel);
        return new AjuanDto(((Number) r.get("id")).longValue(), teks(r.get("npa")), teks(r.get("name")), teks(r.get("email")),
                teks(r.get("phone_number")), angka(r.get("jumlah")), tanggal(r.get("tanggal_maruf")), waktu(r.get("dibuat")),
                teks(r.get("status")), teks(r.get("nama_lengkap")), teks(r.get("pw")), teks(r.get("nama_pw")),
                teks(r.get("pd")), teks(r.get("nama_pd")), teks(r.get("pc")), teks(r.get("nama_pc")), berkas);
    }

    @Transactional(readOnly = true)
    public Unduhan unduh(Jwt jwt, JenisAjuan j, long id, String berkasId) {
        Akses.wajib(jwt, j.izin("read"));
        Map<String, Object> a = baris(j, id);
        String kunci;
        String nama;
        if (BERKAS_EXCEL.equals(berkasId) || BERKAS_FOTO.equals(berkasId)) {
            nama = teks(a.get(BERKAS_EXCEL.equals(berkasId) ? "path_excel" : "path_image"));
            if (nama == null) {
                throw tidakAda();
            }
            kunci = j.kunci(teks(a.get("path_folder")), nama);
        } else {
            long idBerkas;
            try {
                idBerkas = Long.parseLong(berkasId);
            } catch (NumberFormatException e) {
                throw tidakAda();
            }
            List<Map<String, Object>> f = jdbc.queryForList("select path_folder, path from " + j.tabelBerkas
                    + " where id = ? and " + j.kolomInduk + " = ?", idBerkas, id);
            if (f.isEmpty()) {
                throw tidakAda();
            }
            nama = teks(f.getFirst().get("path"));
            kunci = j.kunci(teks(f.getFirst().get("path_folder")), nama);
        }
        return new Unduhan(nama, tipeKonten(nama), ambil(kunci));
    }

    // ------------------------------------------------------------------ setujui & tolak

    public SetujuiAjuanDto setujui(Jwt jwt, JenisAjuan j, long id) {
        Akses.wajib(jwt, j.izin("approve"));
        Map<String, Object> a = wajibSubmitted(j, id);
        String pengaju = teks(a.get("email"));
        Set<String> penerima = new LinkedHashSet<>();
        List<String> tidakDikenal = new ArrayList<>();
        int diperbarui = 0;

        if (j == JenisAjuan.HEREGISTRASI) {
            Set<String> npa = new LinkedHashSet<>();
            for (String kunci : kunciExcel(j, a)) {
                try {
                    ExcelHeregistrasi.Isi isi = ExcelHeregistrasi.baca(ambil(kunci));
                    npa.addAll(isi.npa());
                    penerima.addAll(isi.email());
                } catch (BusinessException e) {
                    throw e;
                } catch (Exception e) {
                    log.warn("Excel heregistrasi {} tidak terbaca: {}", kunci, e.getMessage());
                    throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "EXCEL_TIDAK_TERBACA",
                            "Berkas Excel ajuan tidak dapat dibaca. Pastikan formatnya .xlsx/.xls.");
                }
            }
            if (npa.isEmpty()) {
                throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "EXCEL_KOSONG",
                        "Tidak ada NPA (kolom A, mulai baris 2) di Excel ajuan ini.");
            }
            Set<String> dikenal = new LinkedHashSet<>(jdbc.queryForList("select npa from t_anggota where deleted_at is null and npa in ("
                    + npa.stream().map(x -> "?").collect(Collectors.joining(",")) + ")", String.class, npa.toArray()));
            if (dikenal.isEmpty()) {
                throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "NPA_TIDAK_DIKENAL",
                        "Daftar NPA di Excel tidak dikenali sistem. Periksa kembali datanya.");
            }
            npa.stream().filter(n -> !dikenal.contains(n)).forEach(tidakDikenal::add);
            LocalDate masaAktif = LocalDate.of(LocalDate.now().getYear(), 12, 31);
            List<Object> isi = new ArrayList<>();
            isi.add(java.sql.Date.valueOf(masaAktif));
            isi.add(Timestamp.valueOf(LocalDateTime.now()));
            isi.addAll(dikenal);
            diperbarui = jdbc.update("update t_anggota set status_her = 'SUDAH_BAYAR', masa_aktif_kta = ?, last_updated = ? "
                    + "where deleted_at is null and npa in (" + dikenal.stream().map(x -> "?").collect(Collectors.joining(",")) + ")",
                    isi.toArray());
        }
        ubahStatus(j, id, APPROVED);
        if (pengaju != null) {
            penerima.add(pengaju);
        }
        log.info("{} {} disetujui oleh {} ({} anggota diperbarui, {} NPA tidak dikenal)", j.label, id, jwt.getSubject(),
                diperbarui, tidakDikenal.size());
        String subjek = j == JenisAjuan.HEREGISTRASI ? "Heregistrasi Berhasil" : "Ajuan Data Rekap Registrasi Berhasil";
        String html = j == JenisAjuan.HEREGISTRASI ? htmlHerDisetujui()
                : htmlRekapDisetujui(j == JenisAjuan.REKAP_MUHADLOROH ? "peserta Pra Ma'ruf" : "calon Anggota");
        setelahCommit(() -> penerima.forEach(e -> kirim(e, subjek, html)));
        return new SetujuiAjuanDto(id, APPROVED, diperbarui, tidakDikenal);
    }

    public void tolak(Jwt jwt, JenisAjuan j, long id) {
        Akses.wajib(jwt, j.izin("setstatus"));
        Map<String, Object> a = wajibSubmitted(j, id);
        ubahStatus(j, id, REJECTED);
        log.info("{} {} ditolak oleh {}", j.label, id, jwt.getSubject());
        String email = teks(a.get("email"));
        String subjek = j == JenisAjuan.HEREGISTRASI ? "Heregistrasi Ditolak" : "Registrasi Ditolak";
        String html = htmlDitolak(j == JenisAjuan.HEREGISTRASI ? "Heregistrasi" : "Registrasi");
        setelahCommit(() -> kirim(email, subjek, html));
    }

    /** Excel ajuan: kolom lama path_excel lalu berkas bertipe excel. */
    List<String> kunciExcel(JenisAjuan j, Map<String, Object> a) {
        List<String> kunci = new ArrayList<>();
        if (teks(a.get("path_excel")) != null) {
            kunci.add(j.kunci(teks(a.get("path_folder")), teks(a.get("path_excel"))));
        }
        jdbc.queryForList("select path_folder, path from " + j.tabelBerkas + " where " + j.kolomInduk
                        + " = ? and filetype = 'excel' order by id", a.get("id"))
                .forEach(f -> kunci.add(j.kunci(teks(f.get("path_folder")), teks(f.get("path")))));
        if (kunci.isEmpty()) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "EXCEL_TIDAK_ADA", "Ajuan ini tidak memiliki berkas Excel.");
        }
        return kunci;
    }

    // ------------------------------------------------------------------ bantuan

    private Map<String, Object> baris(JenisAjuan j, long id) {
        List<Map<String, Object>> r = jdbc.queryForList("select id, email, status, path_folder, path_excel, path_image from "
                + j.tabel + " where id = ? and deleted_at is null", id);
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "AJUAN_TIDAK_ADA", j.label + " tidak ditemukan.");
        }
        return r.getFirst();
    }

    private Map<String, Object> wajibSubmitted(JenisAjuan j, long id) {
        Map<String, Object> a = baris(j, id);
        if (!SUBMITTED.equals(teks(a.get("status")))) {
            throw new BusinessException(HttpStatus.CONFLICT, "AJUAN_SUDAH_DIPROSES",
                    j.label + " ini sudah berstatus " + teks(a.get("status")) + ".");
        }
        return a;
    }

    private void ubahStatus(JenisAjuan j, long id, String status) {
        jdbc.update("update " + j.tabel + " set status = ?, updated_at = ? where id = ?", status,
                Timestamp.valueOf(LocalDateTime.now()), id);
    }

    private byte[] ambil(String kunci) {
        try {
            byte[] isi = storage.downloadFile(kunci);
            if (isi == null) {
                throw tidakAda();
            }
            return isi;
        } catch (BusinessException e) {
            throw e;
        } catch (S3Exception e) {
            log.warn("Berkas S3 {} gagal diambil (HTTP {}): {}", kunci, e.statusCode(), e.getMessage());
            if (e instanceof NoSuchKeyException || e.statusCode() == 404) {
                throw tidakAda();
            }
            throw penyimpananGagal();
        } catch (Exception e) {
            log.warn("Berkas S3 {} gagal diambil: {}", kunci, e.getMessage());
            throw penyimpananGagal();
        }
    }

    private static BusinessException penyimpananGagal() {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "PENYIMPANAN_TIDAK_TERSEDIA",
                "Penyimpanan berkas sedang tidak dapat diakses. Hubungi admin sistem.");
    }

    private void kirim(String email, String subjek, String html) {
        if (email == null) {
            return;
        }
        try {
            mail.sendHtmlEmail(email.trim(), subjek, html);
        } catch (Exception e) {
            log.error("Gagal mengirim email '{}': {}", subjek, e.getMessage());
        }
    }

    static String tipeKonten(String nama) {
        String n = nama == null ? "" : nama.toLowerCase();
        if (n.endsWith(".xlsx")) {
            return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        }
        if (n.endsWith(".xls")) {
            return "application/vnd.ms-excel";
        }
        if (n.endsWith(".png")) {
            return "image/png";
        }
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (n.endsWith(".pdf")) {
            return "application/pdf";
        }
        return "application/octet-stream";
    }

    private static BusinessException tidakAda() {
        return new BusinessException(HttpStatus.NOT_FOUND, "BERKAS_TIDAK_ADA", "Berkas tidak ditemukan di penyimpanan.");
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

    private static String bingkai(String isi) {
        return """
                <!DOCTYPE html><html lang="id"><head><meta charset="UTF-8"></head>
                <body style="margin:0;padding:24px;font-family:'Segoe UI',Tahoma,sans-serif;background:#f5f5f5;color:#333">
                <div style="max-width:560px;margin:auto;background:#fff;border-radius:12px;padding:24px">
                <p style="font-weight:600;color:#be185d;margin-top:0">Pimpinan Pusat Pemudi Persatuan Islam</p>
                %s
                <p style="margin-bottom:0">Bidang Administrasi PP. Pemudi Persis</p>
                </div></body></html>""".formatted(isi);
    }

    static String htmlRekapDisetujui(String siapa) {
        return bingkai("<p>Alhamdulillahirobbil 'alamin,</p><p>Jazakumullohu khoiron katsiron, pengajuan data " + siapa + " "
                + "Pemudi Persis " + LocalDate.now().getYear() + " telah kami proses. Dengan ini anti telah membantu proses "
                + "digitalisasi data Anggota di Pemudi PERSIS.</p>");
    }

    static String htmlHerDisetujui() {
        return bingkai("<p>Alhamdulillahirobbil 'alamin,</p><p>Jazakumullohu khoiron katsiron, anti telah membayar Infaq "
                + "Heregistrasi Anggota Pemudi Persis " + LocalDate.now().getYear() + ". Dengan ini anti telah membantu proses "
                + "digitalisasi data Anggota di Pemudi PERSIS. Silakan login kembali di Annisa Online.</p>");
    }

    static String htmlDitolak(String apa) {
        return bingkai("<p>Afwan, " + apa + " Anti ditolak. Silakan hubungi Admin PP dan cek kesalahannya kemudian perbaiki.</p>");
    }

    static String teks(Object v) {
        return v == null || v.toString().isBlank() ? null : v.toString().trim();
    }

    static Integer angka(Object v) {
        String s = teks(v);
        if (s == null) {
            return null;
        }
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String tanggal(Object v) {
        String s = teks(v);
        return s == null || s.length() < 10 || s.startsWith("0000") ? null : s.substring(0, 10);
    }

    private static String waktu(Object v) {
        String s = teks(v);
        return s == null || s.startsWith("0000") ? null : s.replace(' ', 'T');
    }
}

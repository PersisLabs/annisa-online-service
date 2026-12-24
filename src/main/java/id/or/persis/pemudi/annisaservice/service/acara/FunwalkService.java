package id.or.persis.pemudi.annisaservice.service.acara;

import id.or.persis.pemudi.annisaservice.dto.acara.AcaraPublikDto;
import id.or.persis.pemudi.annisaservice.dto.acara.FunwalkDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.34
 */

/**
 * Fun Walk GLM (port FunwalkController): pendaftaran publik tanpa kuota & tanpa bayar, e-tiket bertanda tangan,
 * check-in dari QR, serta halaman admin (daftar, ekspor, check-in manual, hapus). E-tiket dibuat saat diminta, tidak disimpan.
 */
@Slf4j
@Service
@Transactional
public class FunwalkService {

    static final String TABEL = "t_funwalk_registrasi";
    static final String SLUG = NotifikasiAcara.FUNWALK;
    private static final String KOLOM = "id, registration_id, status_anggota, npa, nama_lengkap, no_hp, email, nama_pc, jenis_kelamin, "
            + "nama_pendamping, no_kontak_pendamping, checked_in_at";
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern HP = Pattern.compile("^\\+?[0-9]{9,15}$");
    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.forLanguageTag("id"))
            .withZone(ZoneId.of("Asia/Jakarta"));

    /** Baris funwalk: data umum dalam bentuk Peserta (status selalu terdaftar) plus kolom khusus funwalk. */
    record Baris(Peserta p, String jenisKelamin, String ketuaRegu, String kontakKetua) {
        boolean ikhwan() {
            return !p.anggota() && "L".equals(jenisKelamin);
        }
    }

    static final RowMapper<Baris> PETA = (rs, i) -> new Baris(new Peserta(rs.getLong("id"), rs.getString("registration_id"), AcaraService.TERDAFTAR,
            rs.getString("status_anggota"), rs.getString("npa"), rs.getString("nama_lengkap"), rs.getString("no_hp"), rs.getString("email"),
            rs.getString("nama_pc"), null, instan(rs.getTimestamp("checked_in_at")), null, null),
            rs.getString("jenis_kelamin"), rs.getString("nama_pendamping"), rs.getString("no_kontak_pendamping"));

    private final JdbcTemplate jdbc;
    private final StorageService storage;
    private final PenjagaPublik penjaga;
    private final AcaraProperties props;
    private final NotifikasiAcara notifikasi;
    private final TandaTiket tanda;
    private final String nomorAdmin;
    private final String jerseyKontak;
    private final SecureRandom acak = new SecureRandom();

    public FunwalkService(JdbcTemplate jdbc, StorageService storage, PenjagaPublik penjaga, AcaraProperties props, NotifikasiAcara notifikasi,
                          TandaTiket tanda, @Value("${annisa.funwalk.admin-wa:}") String nomorAdmin,
                          @Value("${annisa.funwalk.jersey-kontak:}") String jerseyKontak) {
        this.jdbc = jdbc;
        this.storage = storage;
        this.penjaga = penjaga;
        this.props = props;
        this.notifikasi = notifikasi;
        this.tanda = tanda;
        this.nomorAdmin = nomorAdmin;
        this.jerseyKontak = jerseyKontak;
    }

    // ------------------------------------------------------------------ publik

    @Transactional(readOnly = true)
    public FunwalkDto.Info info(String ip) {
        penjaga.periksaCek(ip);
        AcaraProperties.Info i = props.info(SLUG);
        return new FunwalkDto.Info(SLUG, i.getNama(), i.getJudul(), i.getTema(), i.getPengisi(), i.getWaktu(), i.getTempat(),
                NotifikasiAcara.tautanJersey(jerseyKontak));
    }

    @Transactional(readOnly = true)
    public AcaraPublikDto.Anggota cekAnggota(String npa, String ip) {
        penjaga.periksaCek(ip);
        Map<String, Object> a = anggota(bersih(npa));
        return new AcaraPublikDto.Anggota(teks(a.get("npa")), teks(a.get("nama_lengkap")), teks(a.get("nama_pc")));
    }

    public AcaraPublikDto.Hasil daftar(FunwalkDto.Daftar req, String ip) {
        if (req == null) {
            throw salah("Data pendaftaran kosong.");
        }
        penjaga.periksaKirim(ip, req.captcha(), req.situs());
        String status = bersih(req.statusAnggota()).toLowerCase(Locale.ROOT);
        boolean isAnggota = "anggota".equals(status);
        String nama = bersih(req.namaLengkap());
        String hp = nomorHp(req.noHp());
        String email = bersih(req.email());
        String ketua = bersih(req.namaPendamping());
        String kontakKetua = nomorHp(req.noKontakPendamping());
        List<String> galat = new ArrayList<>();
        if (!AcaraService.STATUS_ANGGOTA.contains(status)) {
            galat.add("Pilih status keanggotaan.");
        } else if (isAnggota) {
            if (bersih(req.npa()).isEmpty()) {
                galat.add("NPA wajib diisi.");
            }
            if (ketua.isEmpty() || ketua.length() > 255) {
                galat.add("Nama Ketua Regu wajib diisi.");
            }
            if (!HP.matcher(kontakKetua).matches()) {
                galat.add("No kontak Ketua Regu tidak valid.");
            }
        } else {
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
        if (isAnggota) {
            Map<String, Object> a = anggota(bersih(req.npa()));
            npa = teks(a.get("npa"));
            nama = teks(a.get("nama_lengkap"));
            hp = teks(a.get("no_telpon"));
            email = teks(a.get("email"));
            pc = teks(a.get("nama_pc"));
            jk = null;
            usia = null;
        } else {
            ketua = null;
            kontakKetua = null;
        }

        String noReg = null;
        for (int n = 0; noReg == null; n++) {
            String calon = nomorBaru();
            try {
                jdbc.update("insert into " + TABEL + " (registration_id, status_anggota, npa, nama_lengkap, no_hp, email, nama_pc, nama_pendamping, "
                                + "no_kontak_pendamping, jenis_kelamin, usia, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now(), now())",
                        calon, status, npa, nama, kosongJadiNull(hp), kosongJadiNull(email), pc, ketua, kontakKetua, jk, usia);
                noReg = calon;
            } catch (DuplicateKeyException e) {
                if (n >= 4) {
                    throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "SERVER_RAMAI", "Server sedang ramai. Mohon coba lagi.");
                }
            }
        }
        Baris b = baris("registration_id = ?", noReg);
        log.info("Pendaftaran funwalk {} ({}, {})", noReg, status, ip);
        setelahCommit(() -> {
            notifikasi.eTiketFunwalk(b.p(), b.ketuaRegu(), b.kontakKetua(), b.ikhwan(), jerseyKontak);
            notifikasi.adminFunwalk(b.p(), nomorAdmin);
        });
        return new AcaraPublikDto.Hasil(noReg, nama, AcaraService.TERDAFTAR, null, tanda.buat(SLUG, noReg),
                "Data berhasil dikirim. E-tiket dengan nomor registrasi " + noReg + " telah dikirimkan melalui Email & WhatsApp.");
    }

    @Transactional(readOnly = true)
    public AcaraPublikDto.Tiket tiket(String noReg, String t, String ip) {
        penjaga.periksaCek(ip);
        Peserta p = bertanda(noReg, t).p();
        return new AcaraPublikDto.Tiket(p.registrationId(), p.nama(), Peserta.labelStatusAnggota(p.statusAnggota()), p.npa(), p.namaPc(),
                p.status(), AcaraService.formatWib(p.checkedInAt()), tanda.buat(SLUG, p.registrationId()));
    }

    @Transactional(readOnly = true)
    public byte[] tiketPdf(String noReg, String t, String ip) {
        penjaga.periksaCek(ip);
        Baris b = bertanda(noReg, t);
        return NotifikasiAcara.eTiketFunwalkPdf(props.info(SLUG), b.p(), notifikasi.urlCheckin(SLUG, b.p().registrationId()),
                b.ketuaRegu(), b.kontakKetua(), jerseyKontak);
    }

    public AcaraPublikDto.Checkin checkin(String noReg, String t, String ip) {
        penjaga.periksaCek(ip);
        Peserta p = bertanda(noReg, t).p();
        boolean sudah = p.checkedInAt() != null;
        if (!sudah) {
            jdbc.update("update " + TABEL + " set checked_in_at = now(), updated_at = now() where id = ? and checked_in_at is null", p.id());
            p = baris("id = ?", p.id()).p();
        }
        return new AcaraPublikDto.Checkin(p.registrationId(), p.nama(), Peserta.labelStatusAnggota(p.statusAnggota()), p.npa(), p.namaPc(),
                sudah, AcaraService.formatWib(p.checkedInAt()));
    }

    // ------------------------------------------------------------------ admin

    @Transactional(readOnly = true)
    public List<FunwalkDto.Peserta> daftarAdmin(Jwt jwt) {
        Akses.wajib(jwt, SLUG + ".read");
        return jdbc.query("select " + KOLOM + ", usia, created_at from " + TABEL + " order by created_at desc, id desc", (rs, i) ->
                new FunwalkDto.Peserta(rs.getLong("id"), rs.getString("registration_id"), rs.getString("status_anggota"), rs.getString("npa"),
                        rs.getString("nama_lengkap"), rs.getString("no_hp"), rs.getString("email"), rs.getString("nama_pc"),
                        rs.getString("nama_pendamping"), rs.getString("no_kontak_pendamping"), rs.getString("jenis_kelamin"),
                        (Integer) rs.getObject("usia", Integer.class), iso(rs.getTimestamp("checked_in_at")), iso(rs.getTimestamp("created_at"))));
    }

    @Transactional(readOnly = true)
    public byte[] ekspor(Jwt jwt) {
        List<FunwalkDto.Peserta> l = new ArrayList<>(daftarAdmin(jwt));
        l.sort((a, b) -> Long.compare(a.id(), b.id()));
        String[] judul = {"No", "No. Registrasi", "Nama Lengkap", "Status", "NPA", "No HP", "Email", "PC", "Ketua Regu", "No. Kontak Ketua Regu",
                "Jenis Kelamin", "Usia", "Check-in", "Tanggal Daftar"};
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sh = wb.createSheet("Peserta Funwalk");
            Row h = sh.createRow(0);
            for (int i = 0; i < judul.length; i++) {
                h.createCell(i).setCellValue(judul[i]);
            }
            int n = 1;
            for (FunwalkDto.Peserta p : l) {
                Row r = sh.createRow(n);
                Object[] v = {n, p.registrationId(), p.nama(), Peserta.labelStatusAnggota(p.statusAnggota()), p.npa(), p.noHp(), p.email(), p.namaPc(),
                        p.namaPendamping(), p.noKontakPendamping(),
                        "L".equals(p.jenisKelamin()) ? "Laki-laki" : "P".equals(p.jenisKelamin()) ? "Perempuan" : null, p.usia(),
                        tanggal(p.checkedInAt()), tanggal(p.createdAt())};
                for (int i = 0; i < v.length; i++) {
                    if (v[i] instanceof Number num) {
                        r.createCell(i).setCellValue(num.doubleValue());
                    } else if (v[i] != null) {
                        r.createCell(i).setCellValue(v[i].toString());
                    }
                }
                n++;
            }
            for (int i = 0; i < judul.length; i++) {
                sh.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "EKSPOR_GAGAL", "Ekspor gagal dibuat.");
        }
    }

    public void checkinAdmin(Jwt jwt, long id, boolean hadir) {
        Akses.wajib(jwt, SLUG + ".update");
        int n = jdbc.update("update " + TABEL + " set checked_in_at = " + (hadir ? "coalesce(checked_in_at, now())" : "null")
                + ", updated_at = now() where id = ?", id);
        if (n == 0) {
            throw tidakAda();
        }
    }

    /** Hapus peserta; QR & e-tiket yang dulu disimpan aplikasi lama di S3 ikut dibersihkan setelah commit. */
    public void hapus(Jwt jwt, long id) {
        Akses.wajib(jwt, SLUG + ".delete");
        List<String> l = jdbc.queryForList("select registration_id from " + TABEL + " where id = ?", String.class, id);
        if (l.isEmpty()) {
            throw tidakAda();
        }
        jdbc.update("delete from " + TABEL + " where id = ?", id);
        String noReg = l.getFirst();
        if (noReg != null && noReg.matches("[A-Z0-9]{4}")) {
            setelahCommit(() -> {
                for (String kunci : List.of("funwalk/qrcode/" + noReg + ".png", "funwalk/eticket/" + noReg + ".pdf")) {
                    try {
                        BerkasS3.hapus(storage, kunci);
                    } catch (Exception e) {
                        log.warn("Berkas {} gagal dihapus: {}", kunci, e.getMessage());
                    }
                }
            });
        }
    }

    // ------------------------------------------------------------------ bantuan

    private Map<String, Object> anggota(String npa) {
        List<Map<String, Object>> l = npa.isEmpty() ? List.of() : jdbc.queryForList("select a.npa, a.nama_lengkap, a.no_telpon, a.email, pc.nama_pc "
                + "from t_anggota a left join t_pc pc on pc.kd_pc = a.pc where a.npa = ? and a.deleted_at is null", npa);
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "NPA_TIDAK_ADA", "NPA tidak ditemukan. Mohon periksa kembali NPA yang dimasukkan.");
        }
        return l.getFirst();
    }

    private Baris bertanda(String noReg, String t) {
        String kode = bersih(noReg).toUpperCase(Locale.ROOT);
        List<Baris> l = kode.length() == 4 && tanda.sah(SLUG, kode, t)
                ? jdbc.query("select " + KOLOM + " from " + TABEL + " where registration_id = ?", PETA, kode) : List.of();
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIKET_TIDAK_ADA", "Tiket dengan nomor registrasi " + kode + " tidak ditemukan.");
        }
        return l.getFirst();
    }

    private Baris baris(String where, Object arg) {
        return jdbc.queryForObject("select " + KOLOM + " from " + TABEL + " where " + where, PETA, arg);
    }

    private String nomorBaru() {
        for (int n = 0; n < 50; n++) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                sb.append(AcaraService.KARAKTER.charAt(acak.nextInt(AcaraService.KARAKTER.length())));
            }
            Integer ada = jdbc.queryForObject("select count(*) from " + TABEL + " where registration_id = ?", Integer.class, sb.toString());
            if (ada == null || ada == 0) {
                return sb.toString();
            }
        }
        throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "SERVER_RAMAI", "Server sedang ramai. Mohon coba lagi.");
    }

    private static String nomorHp(String s) {
        return bersih(s).replaceAll("[\\s-]", "");
    }

    private static Instant instan(Timestamp t) {
        return t == null ? null : t.toInstant();
    }

    private static String iso(Timestamp t) {
        return t == null ? null : t.toInstant().toString();
    }

    private static String tanggal(String iso) {
        return iso == null ? null : TANGGAL.format(Instant.parse(iso));
    }

    private static String bersih(String s) {
        return s == null ? "" : s.strip();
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

    private static BusinessException tidakAda() {
        return new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Data peserta tidak ditemukan.");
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

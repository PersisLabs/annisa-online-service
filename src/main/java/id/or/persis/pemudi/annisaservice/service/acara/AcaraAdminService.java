package id.or.persis.pemudi.annisaservice.service.acara;

import id.or.persis.pemudi.annisaservice.dto.acara.AcaraAdminDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.15
 */

/** Admin seminar & talkshow (port SeminarController/TalkshowController admin*, LepasKursiKedaluwarsa, EsyahadahSeminar). */
@Slf4j
@Service
@Transactional
public class AcaraAdminService {

    private static final String KARAKTER_TOKEN = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.forLanguageTag("id"))
            .withZone(ZoneId.of("Asia/Jakarta"));

    private final JdbcTemplate jdbc;
    private final StorageService storage;
    private final AcaraService acara;
    private final AcaraProperties props;
    private final NotifikasiAcara notifikasi;
    private final EsyahadahAcaraPdf esyahadahPdf;
    private final Executor latar;
    private final SecureRandom acak = new SecureRandom();

    public AcaraAdminService(JdbcTemplate jdbc, StorageService storage, AcaraService acara, AcaraProperties props,
                             NotifikasiAcara notifikasi, EsyahadahAcaraPdf esyahadahPdf,
                             @Qualifier("applicationTaskExecutor") Executor latar) {
        this.jdbc = jdbc;
        this.storage = storage;
        this.acara = acara;
        this.props = props;
        this.notifikasi = notifikasi;
        this.esyahadahPdf = esyahadahPdf;
        this.latar = latar;
    }

    // ------------------------------------------------------------------ daftar & ekspor

    @Transactional(readOnly = true)
    public AcaraAdminDto.Daftar daftar(Jwt jwt, JenisAcara j) {
        Akses.wajib(jwt, j.slug + ".read");
        AcaraService.Kuota k = acara.kuota(j);
        List<Map<String, Object>> rows = jdbc.queryForList("select id, registration_id, status_pendaftaran, token_bayar, dinaikkan_at, "
                + "status_anggota, npa, nama_lengkap, no_hp, email, nama_pc, jenis_kelamin, usia, infaq_amount, bukti_transfer_url, "
                + "checked_in_at, " + (j == JenisAcara.SEMINAR ? "esyahadah_sent_at" : "null esyahadah_sent_at") + ", created_at from " + j.tabel
                + " order by created_at desc, id desc");
        Map<Long, Integer> antrean = new HashMap<>();
        rows.stream().filter(r -> AcaraService.CADANGAN.equals(r.get("status_pendaftaran")))
                .map(r -> ((Number) r.get("id")).longValue()).sorted().forEach(id -> antrean.put(id, antrean.size() + 1));
        List<AcaraAdminDto.Peserta> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            long id = ((Number) r.get("id")).longValue();
            String status = teks(r.get("status_pendaftaran"));
            boolean menunggu = AcaraService.MENUNGGU_BAYAR.equals(status);
            Instant naik = instan(r.get("dinaikkan_at"));
            String token = teks(r.get("token_bayar"));
            out.add(new AcaraAdminDto.Peserta(id, teks(r.get("registration_id")), status, antrean.get(id), teks(r.get("status_anggota")),
                    teks(r.get("npa")), teks(r.get("nama_lengkap")), teks(r.get("no_hp")), teks(r.get("email")), teks(r.get("nama_pc")),
                    teks(r.get("jenis_kelamin")), angka(r.get("usia")), angka(r.get("infaq_amount")), kunciBukti(j, teks(r.get("bukti_transfer_url"))) != null,
                    iso(r.get("checked_in_at")), iso(r.get("esyahadah_sent_at")), iso(r.get("created_at")),
                    menunggu && token != null ? notifikasi.urlBayar(j, token) : null,
                    menunggu && naik != null ? AcaraService.formatWib(naik.plusSeconds(3600L * acara.jam(j))) : null));
        }
        return new AcaraAdminDto.Daftar(new AcaraAdminDto.Ringkasan(k.kuota(), k.terisi(), k.sisa(), k.kuotaCadangan(), k.terisiCadangan(),
                adaSyahadah(j)), out);
    }

    @Transactional(readOnly = true)
    public byte[] ekspor(Jwt jwt, JenisAcara j) {
        List<AcaraAdminDto.Peserta> l = new ArrayList<>(daftar(jwt, j).peserta());
        l.sort((a, b) -> Long.compare(a.id(), b.id()));
        String[] judul = {"No", "No. Registrasi", "Pendaftaran", "Nama Lengkap", "Status", "NPA", "No HP", "Email", "PC", "Jenis Kelamin",
                "Usia", "Infaq (Rp)", "Check-in", "Tanggal Daftar"};
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sh = wb.createSheet("Peserta " + props.info(j).getNama().replaceAll("[^A-Za-z0-9 ]", ""));
            Row h = sh.createRow(0);
            for (int i = 0; i < judul.length; i++) {
                h.createCell(i).setCellValue(judul[i]);
            }
            int n = 1;
            for (AcaraAdminDto.Peserta p : l) {
                Row r = sh.createRow(n);
                Object[] v = {n, p.registrationId(), Peserta.labelPendaftaran(p.status()), p.nama(), Peserta.labelStatusAnggota(p.statusAnggota()),
                        p.npa(), p.noHp(), p.email(), p.namaPc(), "L".equals(p.jenisKelamin()) ? "Laki-laki" : "P".equals(p.jenisKelamin()) ? "Perempuan" : null,
                        p.usia(), p.infaq(), tanggal(p.checkedInAt()), tanggal(p.createdAt())};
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

    @Transactional(readOnly = true)
    public Unduhan bukti(Jwt jwt, JenisAcara j, long id) {
        Akses.wajib(jwt, j.slug + ".read");
        List<String> l = jdbc.queryForList("select bukti_transfer_url from " + j.tabel + " where id = ?", String.class, id);
        String kunci = l.isEmpty() ? null : kunciBukti(j, l.getFirst());
        if (kunci == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Bukti transfer tidak ditemukan.");
        }
        String nama = kunci.substring(kunci.lastIndexOf('/') + 1);
        return new Unduhan(nama, BerkasS3.tipeKonten(nama), BerkasS3.ambil(storage, kunci));
    }

    public record Unduhan(String nama, String tipe, byte[] isi) {
    }

    /**
     * Baris baru menyimpan path S3, baris lama URL S3 penuh. Hanya path di folder acara yang dilayani/dihapus,
     * supaya isi kolom yang aneh tidak bisa menunjuk objek lain.
     */
    static String kunciBukti(JenisAcara j, String simpanan) {
        if (simpanan == null || simpanan.isBlank()) {
            return null;
        }
        String k = simpanan.strip();
        if (k.startsWith("http://") || k.startsWith("https://")) {
            int q = k.indexOf('?');
            k = q >= 0 ? k.substring(0, q) : k;
            int host = k.indexOf('/', k.indexOf("://") + 3);
            k = host < 0 ? "" : k.substring(host + 1);
            k = java.net.URLDecoder.decode(k, java.nio.charset.StandardCharsets.UTF_8);
        }
        return k.startsWith(j.slug + "/") && !k.contains("..") ? k : null;
    }

    // ------------------------------------------------------------------ naikkan, check-in, hapus

    public AcaraAdminDto.Naikkan naikkan(Jwt jwt, JenisAcara j, long id) {
        Akses.wajib(jwt, j.slug + ".update");
        Peserta awal = peserta(j, id);
        String token = acara.terkunci(j, () -> {
            Peserta p = acara.peserta(j, "id = ?", id);
            if (!AcaraService.CADANGAN.equals(p.status())) {
                throw new BusinessException(HttpStatus.CONFLICT, "BUKAN_CADANGAN", "Peserta ini bukan cadangan (mungkin sudah dinaikkan).");
            }
            AcaraService.Kuota k = acara.kuota(j);
            if (k.penuh()) {
                throw new BusinessException(HttpStatus.CONFLICT, "KURSI_PENUH", "Kursi utama masih penuh (" + k.kuota()
                        + " peserta). Hapus peserta yang batal terlebih dahulu.");
            }
            String t = tokenBaru();
            jdbc.update("update " + j.tabel + " set status_pendaftaran = 'menunggu_bayar', token_bayar = ?, dinaikkan_at = now(), updated_at = now() "
                    + "where id = ? and status_pendaftaran = 'cadangan'", t, id);
            return t;
        });
        Peserta p = acara.peserta(j, "id = ?", id);
        String link = notifikasi.urlBayar(j, token);
        String batas = AcaraService.formatWib(acara.batasBayar(j, p));
        setelahCommit(() -> notifikasi.dinaikkan(j, p, link, batas));
        log.info("{} {} dinaikkan dari cadangan", j.slug, awal.registrationId());
        return new AcaraAdminDto.Naikkan(p.registrationId(), link, batas, p.nama() + " dinaikkan. Link pembayaran telah dikirim melalui Email & WhatsApp, berlaku sampai "
                + batas + ".");
    }

    public void checkin(Jwt jwt, JenisAcara j, long id, boolean hadir) {
        Akses.wajib(jwt, j.slug + ".update");
        Peserta p = peserta(j, id);
        if (hadir && !AcaraService.TERDAFTAR.equals(p.status())) {
            throw new BusinessException(HttpStatus.CONFLICT, "BELUM_TERDAFTAR", "Hanya peserta terdaftar yang dapat ditandai hadir.");
        }
        jdbc.update("update " + j.tabel + " set checked_in_at = " + (hadir ? "coalesce(checked_in_at, now())" : "null") + ", updated_at = now() where id = ?", id);
    }

    public void hapus(Jwt jwt, JenisAcara j, long id) {
        Akses.wajib(jwt, j.slug + ".delete");
        List<String> l = jdbc.queryForList("select bukti_transfer_url from " + j.tabel + " where id = ?", String.class, id);
        if (l.isEmpty()) {
            throw tidakAda();
        }
        jdbc.update("delete from " + j.tabel + " where id = ?", id);
        String kunci = kunciBukti(j, l.getFirst());
        // Barisnya sudah terhapus; berkas yang gagal dihapus cukup dicatat.
        if (kunci != null) {
            setelahCommit(() -> {
                try {
                    BerkasS3.hapus(storage, kunci);
                } catch (Exception e) {
                    log.error("Bukti {} gagal dihapus: {}", kunci, e.getMessage());
                }
            });
        }
    }

    // ------------------------------------------------------------------ e-syahadah

    @Transactional(readOnly = true)
    public Unduhan esyahadah(Jwt jwt, JenisAcara j, long id) {
        Akses.wajib(jwt, j.slug + ".read");
        Peserta p = pesertaSyahadah(j, id);
        String nama = EsyahadahAcaraPdf.rapikanNama(p.nama());
        return new Unduhan("e-syahadah-" + j.slug + "-" + p.registrationId() + ".pdf", "application/pdf",
                esyahadahPdf.buat(props.info(j).getTemplatSyahadah(), nama));
    }

    @Transactional(readOnly = true)
    public String kirimEsyahadah(Jwt jwt, JenisAcara j, long id) {
        Akses.wajib(jwt, j.slug + ".update");
        Peserta p = pesertaSyahadah(j, id);
        if (p.email() == null || p.email().isBlank()) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "TANPA_EMAIL", "Peserta " + p.registrationId()
                    + " tidak memiliki alamat email. Gunakan unduh PDF lalu kirim manual.");
        }
        if (!kirim(j, p)) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "KIRIM_GAGAL", "E-syahadah gagal dikirim. Mohon coba lagi.");
        }
        return "E-syahadah a.n. " + p.nama() + " telah dikirim ke " + p.email() + ".";
    }

    @Transactional(readOnly = true)
    public AcaraAdminDto.Jumlah kirimSemua(Jwt jwt, JenisAcara j) {
        Akses.wajib(jwt, j.slug + ".update");
        if (!adaSyahadah(j)) {
            throw tanpaSyahadah();
        }
        List<Long> ids = jdbc.queryForList("select id from " + j.tabel + " where checked_in_at is not null and esyahadah_sent_at is null "
                + "and email is not null and email <> '' and status_pendaftaran = 'terdaftar' order by id", Long.class);
        if (!ids.isEmpty()) {
            latar.execute(() -> {
                int ok = 0;
                for (Long id : ids) {
                    try {
                        Peserta p = acara.peserta(j, "id = ?", id);
                        if (kirim(j, p)) {
                            ok++;
                        }
                    } catch (Exception e) {
                        log.error("E-syahadah {} id {} gagal: {}", j.slug, id, e.getMessage());
                    }
                }
                log.info("E-syahadah {} terkirim {}/{}", j.slug, ok, ids.size());
            });
        }
        return new AcaraAdminDto.Jumlah(ids.size(), ids.isEmpty() ? "Semua peserta yang sudah check-in telah dikirimi e-syahadah."
                : "E-syahadah untuk " + ids.size() + " peserta sedang dikirim lewat email. Muat ulang tabel beberapa menit lagi untuk melihat statusnya.");
    }

    private boolean kirim(JenisAcara j, Peserta p) {
        String nama = EsyahadahAcaraPdf.rapikanNama(p.nama());
        byte[] pdf = esyahadahPdf.buat(props.info(j).getTemplatSyahadah(), nama);
        boolean ok = notifikasi.esyahadah(j, p, nama, pdf);
        if (ok) {
            jdbc.update("update " + j.tabel + " set esyahadah_sent_at = now() where id = ?", p.id());
        }
        return ok;
    }

    private Peserta pesertaSyahadah(JenisAcara j, long id) {
        if (!adaSyahadah(j)) {
            throw tanpaSyahadah();
        }
        Peserta p = peserta(j, id);
        if (p.checkedInAt() == null) {
            throw new BusinessException(HttpStatus.CONFLICT, "BELUM_CHECKIN", "E-syahadah hanya untuk peserta yang sudah check-in.");
        }
        return p;
    }

    private boolean adaSyahadah(JenisAcara j) {
        return j == JenisAcara.SEMINAR && !props.info(j).getTemplatSyahadah().isBlank();
    }

    // ------------------------------------------------------------------ penjadwal kedaluwarsa

    /** Tandai menunggu bayar yang lewat tenggat sebagai kedaluwarsa (bersyarat per baris) lalu beri tahu pesertanya. */
    public int lepasKedaluwarsa(JenisAcara j) {
        List<Long> ids = jdbc.queryForList("select id from " + j.tabel + " where status_pendaftaran = 'menunggu_bayar' "
                + "and dinaikkan_at < now() - interval ? hour", Long.class, acara.jam(j));
        int n = 0;
        for (Long id : ids) {
            if (jdbc.update("update " + j.tabel + " set status_pendaftaran = 'kedaluwarsa', updated_at = now() "
                    + "where id = ? and status_pendaftaran = 'menunggu_bayar'", id) == 1) {
                Peserta p = acara.peserta(j, "id = ?", id);
                String batas = AcaraService.formatWib(acara.batasBayar(j, p));
                setelahCommit(() -> notifikasi.kedaluwarsa(j, p, batas));
                log.info("{}: {} kedaluwarsa", j.slug, p.registrationId());
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ bantuan

    private Peserta peserta(JenisAcara j, long id) {
        List<Peserta> l = jdbc.query("select id, registration_id, status_pendaftaran, status_anggota, npa, nama_lengkap, no_hp, email, nama_pc, "
                + "infaq_amount, checked_in_at, dinaikkan_at, token_bayar from " + j.tabel + " where id = ?", AcaraService.PETA, id);
        if (l.isEmpty()) {
            throw tidakAda();
        }
        return l.getFirst();
    }

    private String tokenBaru() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 40; i++) {
            sb.append(KARAKTER_TOKEN.charAt(acak.nextInt(KARAKTER_TOKEN.length())));
        }
        return sb.toString();
    }

    private static BusinessException tidakAda() {
        return new BusinessException(HttpStatus.NOT_FOUND, "TIDAK_ADA", "Peserta tidak ditemukan.");
    }

    private static BusinessException tanpaSyahadah() {
        return new BusinessException(HttpStatus.NOT_FOUND, "TANPA_SYAHADAH", "Acara ini tidak memiliki e-syahadah.");
    }

    private static String tanggal(String iso) {
        return iso == null ? null : TANGGAL.format(Instant.parse(iso));
    }

    private static Instant instan(Object o) {
        return o instanceof Timestamp t ? t.toInstant() : o instanceof java.time.LocalDateTime l ? l.atZone(ZoneId.systemDefault()).toInstant() : null;
    }

    private static String iso(Object o) {
        Instant i = instan(o);
        return i == null ? null : i.toString();
    }

    private static Integer angka(Object o) {
        return o instanceof Number n ? n.intValue() : null;
    }

    private static String teks(Object o) {
        return o == null ? null : o.toString();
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

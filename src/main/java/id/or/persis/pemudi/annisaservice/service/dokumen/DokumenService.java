package id.or.persis.pemudi.annisaservice.service.dokumen;

import id.or.persis.pemudi.annisaservice.dto.dokumen.DokumenDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.Timestamp;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 05.14
 */

/**
 * Arsip dokumen (t_document), mengikuti aplikasi lama: semua pengguna login boleh melihat & mengunggah; hapus hanya
 * superadmin / admin_pp / tasykil_pp. Berkas di S3 berkunci {@code files/<path>}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DokumenService {

    static final Set<String> ROLE_HAPUS = Set.of("superadmin", "admin_pp", "tasykil_pp");
    static final Set<String> EKSTENSI = Set.of("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "jpg", "jpeg", "png");
    static final long MAKS_BYTE = 10L * 1024 * 1024;
    private static final DateTimeFormatter AWALAN = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private static final String SQL = """
            select d.id, d.id_anggota, d.path, d.filetype, cast(d.created_at as char) dibuat, a.npa, a.nama_lengkap
            from t_document d
                     left join t_anggota a on a.id_anggota = d.id_anggota
            """;

    private final JdbcTemplate jdbc;
    private final StorageService storage;

    @Transactional(readOnly = true)
    public List<DokumenDto> daftar(Jwt jwt) {
        boolean hapus = bolehHapus(jwt);
        return jdbc.queryForList(SQL + " order by d.created_at desc, d.id desc").stream().map(r -> dto(r, hapus)).toList();
    }

    public DokumenDto unggah(Jwt jwt, String namaAsli, byte[] isi) {
        if (isi == null || isi.length == 0) {
            throw salah("BERKAS_KOSONG", "Pilih berkas terlebih dahulu.");
        }
        if (isi.length > MAKS_BYTE) {
            throw salah("BERKAS_TERLALU_BESAR", "Ukuran berkas melebihi batas 10 MB.");
        }
        String nama = namaAman(namaAsli);
        String ext = ekstensi(nama);
        if (!EKSTENSI.contains(ext)) {
            throw salah("JENIS_BERKAS_DITOLAK", "Jenis berkas tidak didukung. Gunakan PDF, Word, Excel, PowerPoint, JPG, atau PNG.");
        }
        List<Map<String, Object>> a = jdbc.queryForList(
                "select id_anggota from t_anggota where npa = ? and deleted_at is null", jwt.getSubject());
        if (a.isEmpty()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "BUKAN_ANGGOTA", "Akun ukhti belum terhubung dengan data anggota.");
        }
        String path = LocalDateTime.now().format(AWALAN) + "_" + nama;
        BerkasS3.simpan(storage, "files/" + path, isi, BerkasS3.tipeKonten(nama));
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        try {
            jdbc.update("insert into t_document (id_anggota, path, filetype, created_at, updated_at) values (?, ?, ?, ?, ?)",
                    a.getFirst().get("id_anggota"), path, ext, now, now);
        } catch (RuntimeException e) {
            BerkasS3.hapus(storage, "files/" + path);
            throw e;
        }
        Long id = jdbc.queryForObject("select max(id) from t_document where path = ?", Long.class, path);
        log.info("Dokumen {} ({} byte) diunggah oleh {}", path, isi.length, jwt.getSubject());
        return dto(jdbc.queryForList(SQL + " where d.id = ?", id).getFirst(), bolehHapus(jwt));
    }

    @Transactional(readOnly = true)
    public BerkasS3.Unduhan unduh(long id) {
        Map<String, Object> r = baris(id);
        String path = teks(r.get("path"));
        return new BerkasS3.Unduhan(namaTampil(path), BerkasS3.tipeKonten(path), BerkasS3.ambil(storage, "files/" + path));
    }

    public void hapus(Jwt jwt, long id) {
        if (!bolehHapus(jwt)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "AKSES_DITOLAK", "Hapus dokumen hanya oleh admin/tasykil PP.");
        }
        String path = teks(baris(id).get("path"));
        jdbc.update("delete from t_document where id = ?", id);
        log.info("Dokumen {} ({}) dihapus oleh {}", id, path, jwt.getSubject());
        // Objek S3 dihapus setelah baris terhapus; bila gagal, baris dikembalikan lewat rollback.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void beforeCommit(boolean readOnly) {
                    BerkasS3.hapus(storage, "files/" + path);
                }
            });
        } else {
            BerkasS3.hapus(storage, "files/" + path);
        }
    }

    // ------------------------------------------------------------------ bantuan

    private Map<String, Object> baris(long id) {
        List<Map<String, Object>> r = jdbc.queryForList(SQL + " where d.id = ?", id);
        if (r.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "DOKUMEN_TIDAK_ADA", "Dokumen tidak ditemukan.");
        }
        return r.getFirst();
    }

    static boolean bolehHapus(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        return roles != null && roles.stream().anyMatch(ROLE_HAPUS::contains);
    }

    static DokumenDto dto(Map<String, Object> r, boolean hapus) {
        String path = teks(r.get("path"));
        return new DokumenDto(((Number) r.get("id")).longValue(), namaTampil(path), path, teks(r.get("filetype")),
                teks(r.get("id_anggota")), teks(r.get("npa")), teks(r.get("nama_lengkap")), teks(r.get("dibuat")), hapus);
    }

    /** Buang awalan waktu yyyyMMddHHmmss_ dari nama objek baru. */
    static String namaTampil(String path) {
        return path == null ? null : path.replaceFirst("^\\d{14}_", "");
    }

    /** Nama berkas aman untuk kunci S3: tanpa folder, karakter non-ASCII/aneh diganti '_'. */
    static String namaAman(String asli) {
        String n = asli == null ? "" : asli.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1);
        n = Normalizer.normalize(n, Normalizer.Form.NFKD).replaceAll("\\p{M}", "");
        n = n.replaceAll("[^A-Za-z0-9._ ()-]+", "_").replaceAll("\\s+", " ").trim();
        n = n.replaceAll("^[.]+", "");
        if (n.length() > 150) {
            String ext = ekstensi(n);
            n = n.substring(0, 150 - ext.length() - 1) + "." + ext;
        }
        if (n.isBlank() || !n.contains(".")) {
            throw salah("NAMA_BERKAS_TIDAK_VALID", "Nama berkas tidak valid.");
        }
        return n;
    }

    static String ekstensi(String nama) {
        int i = nama.lastIndexOf('.');
        return i < 0 ? "" : nama.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    private static String teks(Object v) {
        return v == null ? null : v.toString();
    }

    private static BusinessException salah(String kode, String pesan) {
        return new BusinessException(HttpStatus.BAD_REQUEST, kode, pesan);
    }
}

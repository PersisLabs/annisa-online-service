package id.or.persis.pemudi.annisaservice.service.berkas;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 04.14
 */

/** Unduhan berkas dari S3 dengan galat yang seragam: 404 bila berkas tidak ada, 503 bila penyimpanan bermasalah. */
@Slf4j
public final class BerkasS3 {

    private BerkasS3() {
    }

    public record Unduhan(String nama, String tipe, byte[] isi) {
    }

    public static byte[] ambil(StorageService storage, String kunci) {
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

    public static void simpan(StorageService storage, String kunci, byte[] isi, String tipe) {
        try {
            storage.simpan(kunci, isi, tipe);
        } catch (Exception e) {
            log.warn("Berkas S3 {} gagal disimpan: {}", kunci, e.getMessage());
            throw penyimpananGagal();
        }
    }

    /** Hapus objek; objek yang memang tidak ada dianggap berhasil. */
    public static void hapus(StorageService storage, String kunci) {
        try {
            storage.deleteFile(kunci);
        } catch (NoSuchKeyException e) {
            log.info("Berkas S3 {} sudah tidak ada", kunci);
        } catch (Exception e) {
            log.warn("Berkas S3 {} gagal dihapus: {}", kunci, e.getMessage());
            throw penyimpananGagal();
        }
    }

    public static BusinessException tidakAda() {
        return new BusinessException(HttpStatus.NOT_FOUND, "BERKAS_TIDAK_ADA", "Berkas tidak ditemukan di penyimpanan.");
    }

    public static BusinessException penyimpananGagal() {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "PENYIMPANAN_TIDAK_TERSEDIA",
                "Penyimpanan berkas sedang tidak dapat diakses. Hubungi admin sistem.");
    }

    public static String tipeKonten(String nama) {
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
        if (n.endsWith(".webp")) {
            return "image/webp";
        }
        if (n.endsWith(".pdf")) {
            return "application/pdf";
        }
        if (n.endsWith(".docx")) {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        }
        if (n.endsWith(".doc")) {
            return "application/msword";
        }
        return "application/octet-stream";
    }
}

package id.or.persis.pemudi.annisaservice.dto.dokumen;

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

/** Dokumen arsip. nama = nama tampilan (tanpa awalan waktu), path = nama objek di S3 (files/<path>). */
public record DokumenDto(long id, String nama, String path, String tipe, String idAnggota, String npa, String pemilik,
                         String dibuat, boolean bolehHapus) {
}

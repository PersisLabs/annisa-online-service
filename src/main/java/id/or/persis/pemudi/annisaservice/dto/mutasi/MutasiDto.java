package id.or.persis.pemudi.annisaservice.dto.mutasi;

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
 * Satu catatan mutasi anggota antar-PC. {@code tanggal} = {@code yyyy-MM-dd'T'HH:mm}.
 */
public record MutasiDto(long id, String npa, String nama, String asal, String namaAsal, String tujuan,
                        String namaTujuan, String tanggal, boolean dokumen, String foto,
                        /** Nama berkas surat mutasi (S3 mutasi/), null bila belum ada. */
                        String namaDokumen) {
}

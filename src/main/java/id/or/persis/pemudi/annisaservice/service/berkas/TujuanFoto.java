package id.or.persis.pemudi.annisaservice.service.berkas;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 25/12/26
 * Time: 05.40
 */

/**
 * Tempat foto baru unit jam'iyyah: folder S3 (diakhiri "/"), dasar nama berkas seperti Laravel, dan kunci S3 foto lama
 * ({@code null} bila masih foto bawaan).
 *
 * @param folder    mis. {@code images/monografi/pd/}
 * @param dasarNama mis. nama PD (monografi) atau kode unit (performa)
 * @param kunciLama kunci S3 foto lama
 */
public record TujuanFoto(String folder, String dasarNama, String kunciLama) {
}

package id.or.persis.pemudi.annisaservice.dto.publik;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 06.11
 */

/** Hasil cek NPA formulir publik: tanpa email; nomor HP tersamar. */
public record CekAnggotaDto(String npa, String nama, String pc, String telepon) {
}

package id.or.persis.pemudi.annisaservice.dto.esyahadah;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 04.44
 */

/** Terbit manual. Untuk ma'ruf, tempat & tanggal (yyyy-MM-dd) wajib bila belum pernah terbit. */
public record TerbitRequest(String tempat, String tanggal) {
}

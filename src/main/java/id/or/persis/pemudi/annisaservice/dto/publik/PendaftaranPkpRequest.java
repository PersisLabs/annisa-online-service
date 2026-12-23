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

/** PKP (tanggalSelesai diabaikan) / TAM; tanggal yyyy-MM-dd. captcha = token reCAPTCHA v3; situs = honeypot. */
public record PendaftaranPkpRequest(String npa, String lokasi, String tanggal, String tanggalSelesai, String captcha, String situs) {
}

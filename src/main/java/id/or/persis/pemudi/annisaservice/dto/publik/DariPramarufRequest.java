package id.or.persis.pemudi.annisaservice.dto.publik;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 05.39
 */

/** Peserta pra ma'ruf (disetujui PP) mendaftar caang; tempat & tanggal ma'ruf opsional (yyyy-MM-dd). */
public record DariPramarufRequest(String email, String tempatMaruf, String tanggalMarufMulai, String tanggalMarufSelesai,
                                  String captcha, String situs) {
}

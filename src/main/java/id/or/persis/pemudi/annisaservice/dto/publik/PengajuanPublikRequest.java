package id.or.persis.pemudi.annisaservice.dto.publik;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 06.42
 */

/**
 * Registrasi (rekap pembayaran ma'ruf / pra ma'ruf) atau heregistrasi. jenis: CAANG / PRAMARUF (registrasi saja);
 * tanggalMaruf yyyy-MM-dd & jumlah hanya untuk registrasi.
 */
public record PengajuanPublikRequest(String jenis, String npa, String nama, String email, String noHp, String tanggalMaruf,
                                     Integer jumlah, String captcha, String situs) {
}

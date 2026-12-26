package id.or.persis.pemudi.annisaservice.dto.infaq;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 15.23
 */
/** Rekening tujuan transfer infaq; tersedia = false bila belum dikonfigurasi. */
public record RekeningInfaqDto(boolean tersedia, String bank, String nomor, String atasNama) {
}

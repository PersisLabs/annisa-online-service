package id.or.persis.pemudi.annisaservice.dto.infaq;

import java.time.LocalDate;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 12.12
 */
/** Satu tarif infaq bulanan beserta tanggal mulai berlakunya. */
public record TarifInfaqDto(long id, long nominal, LocalDate berlakuMulai, String keterangan) {
}

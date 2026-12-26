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
/** Masa tidak wajib infaq: bulan [mulai, selesai); selesai null berarti masih berjalan. */
public record JedaInfaqDto(long id, LocalDate mulai, LocalDate selesai, String alasan) {
}

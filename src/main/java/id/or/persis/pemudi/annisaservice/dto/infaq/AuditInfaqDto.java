package id.or.persis.pemudi.annisaservice.dto.infaq;

import java.time.LocalDateTime;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 16.00
 */
/** Satu baris jejak audit infaq; dataLama/dataBaru berupa JSON mentah. */
public record AuditInfaqDto(long id, LocalDateTime waktu, String entitas, String idEntitas, String aksi, String noTransaksi,
                            String npa, String nama, String dataLama, String dataBaru, String oleh, String namaOleh, String ip) {
}

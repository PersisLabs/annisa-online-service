package id.or.persis.pemudi.annisaservice.dto.caang;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 05.00
 */

/**
 * Hasil persetujuan massal.
 *
 * @param status    status baru yang diberikan, mis. APPROVED_BY_PD
 * @param disetujui id yang berhasil disetujui
 * @param dilewati  id yang tidak diproses beserta alasannya
 */
public record ApprovalHasilDto(String status, List<Long> disetujui, List<Dilewati> dilewati) {

    public record Dilewati(long id, String alasan) {
    }
}

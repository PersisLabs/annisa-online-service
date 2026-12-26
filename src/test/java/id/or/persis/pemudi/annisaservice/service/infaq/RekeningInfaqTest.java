package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.dto.infaq.RekeningInfaqDto;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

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
class RekeningInfaqTest {

    @Test
    void rekeningLengkapTersedia() {
        assertThat(new RekeningInfaq(" Bank Contoh ", "1234567890", "PP Contoh").rekening())
                .isEqualTo(new RekeningInfaqDto(true, "Bank Contoh", "1234567890", "PP Contoh"));
    }

    @Test
    void rekeningTidakLengkapDianggapBelumAda() {
        assertThat(new RekeningInfaq("Bank Contoh", "", "PP Contoh").rekening())
                .isEqualTo(new RekeningInfaqDto(false, null, null, null));
    }
}

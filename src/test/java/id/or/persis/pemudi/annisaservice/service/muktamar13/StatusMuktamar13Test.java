package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 19.44
 */
class StatusMuktamar13Test {

    @Test
    void ditutupMenolakPendaftaran() {
        StatusMuktamar13 s = new StatusMuktamar13(false);
        assertThat(s.status().pendaftaranBuka()).isFalse();
        assertThat(s.status().pesan()).contains("sudah ditutup");
        assertThatThrownBy(s::pastikanBuka).isInstanceOf(BusinessException.class).hasMessageContaining("sudah ditutup");
    }

    @Test
    void dibukaMengizinkanPendaftaran() {
        StatusMuktamar13 s = new StatusMuktamar13(true);
        s.pastikanBuka();
        assertThat(s.status().pesan()).isNull();
    }
}

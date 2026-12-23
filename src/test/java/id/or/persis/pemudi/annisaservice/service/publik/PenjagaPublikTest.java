package id.or.persis.pemudi.annisaservice.service.publik;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 06.05
 */
class PenjagaPublikTest {

    @Test
    void honeypotTerisiDitolak() {
        PenjagaPublik p = new PenjagaPublik("", 10, 10, 0.5);
        assertThatThrownBy(() -> p.periksaKirim("1.1.1.1", null, "http://spam")).hasMessageContaining("ditolak");
    }

    @Test
    void batasPerIpBerlakuTerpisah() {
        PenjagaPublik p = new PenjagaPublik("", 2, 10, 0.5);
        p.periksaKirim("1.1.1.1", null, null);
        p.periksaKirim("1.1.1.1", null, null);
        assertThatThrownBy(() -> p.periksaKirim("1.1.1.1", null, null))
                .isInstanceOfSatisfying(BusinessException.class, e -> org.assertj.core.api.Assertions.assertThat(e.getHttpStatus())
                        .isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
        assertThatCode(() -> p.periksaKirim("2.2.2.2", null, null)).doesNotThrowAnyException();
    }

    @Test
    void captchaWajibBilaSecretDiisi() {
        PenjagaPublik p = new PenjagaPublik("rahasia-uji", 10, 10, 0.5);
        assertThatThrownBy(() -> p.periksaKirim("1.1.1.1", " ", null)).hasMessageContaining("Verifikasi keamanan");
    }
}

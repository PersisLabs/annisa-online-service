package id.or.persis.pemudi.annisaservice.service.mail;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import id.or.persis.pemudi.annisaservice.config.MailConfig;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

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
class BrevoApiClientTest {

    static MailConfig config(String key) {
        MailConfig c = new MailConfig();
        c.setFrom("noreply@contoh.test");
        c.setBrevoApiKey(key);
        return c;
    }

    @Test
    void aktifHanyaBilaKeyDiisi() {
        assertThat(new BrevoApiClient(config(null)).aktif()).isFalse();
        assertThat(new BrevoApiClient(config("  ")).aktif()).isFalse();
        assertThat(new BrevoApiClient(config("kunci-uji")).aktif()).isTrue();
        assertThat(new BrevoApiClient(config("kunci-uji")).url()).isEqualTo("https://api.brevo.com/v3/smtp/email");
    }

    @Test
    void muatanHtmlDenganLampiranTanpaApiKey() throws Exception {
        BrevoApiClient c = new BrevoApiClient(config("kunci-rahasia-uji"));
        String m = c.muatan(new BrevoApiClient.Surel("siti@mail.test", null, null, null, null, "Judul", "<p>Halo</p>", null,
                List.of(new BrevoApiClient.Lampiran("a.pdf", new byte[]{1, 2, 3}))));
        JsonNode j = new ObjectMapper().readTree(m);
        assertThat(j.at("/sender/email").asText()).isEqualTo("noreply@contoh.test");
        assertThat(j.at("/sender/name").asText()).isEqualTo("CS Annisa Online");
        assertThat(j.at("/to/0/email").asText()).isEqualTo("siti@mail.test");
        assertThat(j.at("/htmlContent").asText()).isEqualTo("<p>Halo</p>");
        assertThat(j.has("textContent")).isFalse();
        assertThat(j.at("/attachment/0/name").asText()).isEqualTo("a.pdf");
        assertThat(j.at("/attachment/0/content").asText()).isEqualTo("AQID");
        assertThat(m).doesNotContain("kunci-rahasia-uji");
    }

    @Test
    void muatanTeksDenganCcDanNamaAlamat() throws Exception {
        String m = new BrevoApiClient(config("k")).muatan(new BrevoApiClient.Surel("A <a@mail.test>, b@mail.test", "c@mail.test", null, "r@mail.test",
                "Panitia <p@mail.test>", "Judul", null, "isi", null));
        JsonNode j = new ObjectMapper().readTree(m);
        assertThat(j.at("/to/0/name").asText()).isEqualTo("A");
        assertThat(j.at("/to/1/email").asText()).isEqualTo("b@mail.test");
        assertThat(j.at("/cc/0/email").asText()).isEqualTo("c@mail.test");
        assertThat(j.at("/replyTo/email").asText()).isEqualTo("r@mail.test");
        assertThat(j.at("/sender/name").asText()).isEqualTo("Panitia");
        assertThat(j.at("/textContent").asText()).isEqualTo("isi");
    }
}

package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 15.05
 */
@ExtendWith(MockitoExtension.class)
class NotifikasiInfaqTest {

    @Mock
    WhatsAppService wa;
    @Mock
    MailService mail;
    @InjectMocks
    NotifikasiInfaq notifikasi;

    private static final KwitansiInfaqPdf.Data DATA = new KwitansiInfaqPdf.Data("INF-202701-000007", "Fulanah Contoh",
            "27.0001", "PC Andir", LocalDate.of(2027, 1, 5), List.of("2027-01"), 20_000, "TUNAI", "Hasanah Contoh", null);

    @Test
    void kirimWaDanEmailBerlampiranKwitansi() {
        notifikasi.kirim(new NotifikasiInfaq.Penerima("Fulanah Contoh", "0811", "fulanah@example.com"), DATA);
        verify(wa).sendWelcomeNotification(eq("0811"), contains("Rp20.000"));
        verify(mail).sendHtmlEmailWithAttachment(eq("fulanah@example.com"), contains("INF-202701-000007"), anyString(),
                eq("Kwitansi-INF-202701-000007.pdf"), any(), eq("application/pdf"));
    }

    @Test
    void kanalKosongDilewati() {
        notifikasi.kirim(new NotifikasiInfaq.Penerima("Fulanah Contoh", " ", null), DATA);
        verify(wa, never()).sendWelcomeNotification(anyString(), anyString());
        verify(mail, never()).sendHtmlEmailWithAttachment(anyString(), anyString(), anyString(), anyString(), any(), anyString());
    }

    @Test
    void namaDiEmailDiloloskan() {
        assertThat(NotifikasiInfaq.surel("<b>X</b>", "Rp20.000", "Januari 2027", "INF-1")).contains("&lt;b&gt;X&lt;/b&gt;");
    }
}

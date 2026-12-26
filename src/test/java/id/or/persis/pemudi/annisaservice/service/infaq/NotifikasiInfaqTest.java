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

    private static final id.or.persis.pemudi.annisaservice.dto.infaq.RekeningInfaqDto REK =
            new id.or.persis.pemudi.annisaservice.dto.infaq.RekeningInfaqDto(true, "Bank Contoh", "1234567890", "PP Contoh");

    @Test
    void notifikasiNonaktifTidakMengirimKwitansi() {
        notifikasi.aktif = false;
        notifikasi.setelahVerifikasi(new NotifikasiInfaq.Penerima("Fulanah Contoh", "0811", "fulanah@example.com"), DATA);
        verify(wa, never()).sendWelcomeNotification(anyString(), anyString());
        verify(mail, never()).sendHtmlEmailWithAttachment(anyString(), anyString(), anyString(), anyString(), any(), anyString());
    }

    @Test
    void pengingatTerkirimLewatDuaKanal() {
        String kanal = notifikasi.pengingat(new NotifikasiInfaq.Penerima("Fulanah Contoh", "0811", "fulanah@example.com"),
                new NotifikasiInfaq.Pengingat("Fulanah Contoh", 2, 30_000, List.of("2027-01", "2027-02"), REK, false));
        assertThat(kanal).isEqualTo("WA,EMAIL");
        verify(wa).sendWelcomeNotification(eq("0811"), contains("1234567890"));
        verify(mail).sendHtmlEmail(eq("fulanah@example.com"), anyString(), contains("Rp30.000"));
    }

    @Test
    void contohPengingatDitandai() {
        String wa = NotifikasiInfaq.pesanPengingat(new NotifikasiInfaq.Pengingat("Fulanah", 1, 15_000, List.of("2027-01"), REK, true),
                "https://contoh.test");
        assertThat(wa).startsWith("[CONTOH PENGINGAT]").contains("https://contoh.test/infaq-saya").contains("Januari 2027");
    }

    @Test
    void konfirmasiBaruKeSemuaBendaharaBilaAktif() {
        notifikasi.aktif = true;
        id.or.persis.pemudi.annisaservice.dto.infaq.PembayaranInfaqDto p = new id.or.persis.pemudi.annisaservice.dto.infaq.PembayaranInfaqDto(
                7, "INF-202701-000007", "27.0001", "Fulanah Contoh", LocalDate.of(2027, 1, 5), 15_000, 1, List.of("2027-01"),
                "TRANSFER", null, "MENUNGGU", "ANGGOTA", "Andir", "27.0001", null, null, null, null, null, null, true);
        notifikasi.konfirmasiBaru(List.of(new NotifikasiInfaq.Penerima("Bendahara A", "0812", null),
                new NotifikasiInfaq.Penerima("Bendahara B", null, "b@example.com")), p);
        verify(wa).sendWelcomeNotification(eq("0812"), contains("INF-202701-000007"));
        verify(mail).sendHtmlEmail(eq("b@example.com"), contains("INF-202701-000007"), contains("/keuangan/verifikasi"));
    }

    @Test
    void konfirmasiBaruDiamBilaNonaktif() {
        notifikasi.aktif = false;
        notifikasi.konfirmasiBaru(List.of(new NotifikasiInfaq.Penerima("Bendahara A", "0812", null)), null);
        verify(wa, never()).sendWelcomeNotification(anyString(), anyString());
    }
}

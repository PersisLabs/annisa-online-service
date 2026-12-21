package id.or.persis.pemudi.annisaservice.service.whatsapp;

import id.or.persis.pemudi.annisaservice.config.WhatsAppConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Service for sending WhatsApp notifications
 * <p>
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 27/10/25
 * Time: 10.00
 */
@Service
@Log4j2
@RequiredArgsConstructor
public class WhatsAppService {
    private final WhatsAppConfig whatsAppConfig;
    private final RestClient restClient;

    /**
     * Send WhatsApp notification with image
     *
     * @param phoneNumber recipient phone number
     * @param message     message content
     */
    public void sendWelcomeNotification(String phoneNumber, String message) {
        try {
            WhatsAppMessageRequest request = WhatsAppMessageRequest.builder()
                    .token(whatsAppConfig.getToken())
                    .target(formatPhoneNumber(phoneNumber))
                    .type("image")
                    .delay(whatsAppConfig.getDelay())
                    .message(message)
                    .url(whatsAppConfig.getImageUrl())
                    .build();

            ResponseEntity<String> response = restClient.post()
                    .uri(whatsAppConfig.getApiUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .toEntity(String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("WhatsApp notification sent successfully to: {}", phoneNumber);
            } else {
                log.error("Failed to send WhatsApp notification to: {}. Status: {}",
                        phoneNumber, response.getStatusCode());
            }
        } catch (Exception e) {
            log.error("Error sending WhatsApp notification to: {}. Error: {}",
                    phoneNumber, e.getMessage(), e);
        }
    }

    /**
     * Format phone number to ensure it starts without '+'
     *
     * @param phoneNumber raw phone number
     * @return formatted phone number
     */
    private String formatPhoneNumber(String phoneNumber) {
        if (phoneNumber == null) {
            return "";
        }
        // Remove '+' if present, as the API expects number without '+'
        return phoneNumber.trim().replace("+", "");
    }

    /**
     * Build welcome message for new anggota with Islamic greetings and prayers
     *
     * @param nama member name
     * @param npa  member NPA
     * @param pw   Pimpinan Wilayah name
     * @param pd   Pimpinan Daerah name
     * @param pc   Pimpinan Cabang name
     * @return formatted message
     */
    public String buildWelcomeMessage(String nama, String npa, String pw, String pd, String pc) {
        return String.format(
                "_Bismillahirrahmaanirrahiim_\n\n" +
                        "*السَّلاَمُ عَلَيْكُمْ وَرَحْمَةُ اللهِ وَبَرَكَاتُهُ*\n" +
                        "*Assalamu'alaikum Warahmatullahi Wabarakatuh*\n\n" +
                        "Ahlan wa sahlan, *Ukhti %s*\n" +
                        "NPA: *%s*\n\n" +
                        "*Alhamdulillah*, Anti telah berhasil terdaftar pada *Sistem Annisa Online* - " +
                        "Sistem Informasi Administrasi Pemudi Persis.\n\n" +
                        "_Tabaarakallahu fiiki_ 🌸\n\n" +
                        "Semoga dengan sistem ini dapat memudahkan administrasi dan memperkuat koordinasi kita " +
                        "sebagai anggota Pemudi Persis dalam menyebarkan dakwah Islam.\n\n" +
                        "━━━━━━━━━━━━━━━━━━━━\n" +
                        "*🏢 INFORMASI ORGANISASI*\n\n" +
                        "📍 *PW (Wilayah):* %s\n" +
                        "📍 *PD (Daerah):* %s\n" +
                        "📍 *PC (Cabang):* %s\n\n" +
                        "━━━━━━━━━━━━━━━━━━━━\n" +
                        "*📱 INFORMASI AKUN*\n\n" +
                        "Untuk mengaktifkan akun Anti, silahkan akses:\n" +
                        "🔗 %s\n\n" +
                        "⚠️ _Penting: Password akan dikirimkan melalui email atau hubungi Admin untuk informasi login._\n\n" +
                        "━━━━━━━━━━━━━━━━━━━━\n" +
                        "*🌐 INFORMASI TAMBAHAN*\n\n" +
                        "🌐 *Microsite:* https://msha.ke/pemudipersis\n" +
                        "🏛️ *Portal:* https://persis.or.id/\n\n" +
                        "━━━━━━━━━━━━━━━━━━━━\n\n" +
                        "Jika mengalami kendala, silahkan hubungi Admin.\n\n" +
                        "_Jazakillahu khairan katsiran_\n" +
                        "_Semoga Allah memberkahi langkah dakwah kita semua_\n\n" +
                        "*وَالسَّلاَمُ عَلَيْكُمْ وَرَحْمَةُ اللهِ وَبَرَكَاتُهُ*\n\n" +
                        "─────────────────────\n" +
                        "*Admin Annisa Online*\n" +
                        "_Pemudi Persis - Persatuan Islam_",
                nama, npa, pw, pd, pc, whatsAppConfig.getRegistrationUrl()
        );
    }
}

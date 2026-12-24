package id.or.persis.pemudi.annisaservice.service.mail;

import id.or.persis.pemudi.annisaservice.config.MailConfig;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 11.46
 */
@Service
@Log4j2
@RequiredArgsConstructor
public class MailService {
    private final MailConfig mailConfig;
    private final JavaMailSender javaMailSender;
    private final BrevoApiClient brevo;

    public void sendMail(MailMessageContent content) {
        if (brevo.aktif()) {
            brevo.kirim(new BrevoApiClient.Surel(content.to(), content.cc(), content.bcc(), content.replyTo(), content.from(), content.subject(),
                    null, content.text(), null));
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        String from = StringUtils.isEmpty(content.from()) ? mailConfig.getFrom() : content.from();

        message.setSubject(content.subject());
        message.setFrom(from);
        message.setTo(content.to());

        if (StringUtils.hasText(content.from())) {
            message.setReplyTo(content.replyTo());
        }

        if (StringUtils.hasText(content.cc())) {
            message.setCc(content.cc());
        }

        if (StringUtils.hasText(content.bcc())) {
            message.setBcc(content.bcc());
        }

        message.setText(content.text());

        javaMailSender.send(message);
    }

    /**
     * Send HTML email
     *
     * @param to          recipient email
     * @param subject     email subject
     * @param htmlContent HTML content
     */
    /** Email HTML dengan satu lampiran (mis. PDF e-Syahadah). Melempar RuntimeException bila gagal. */
    public void sendHtmlEmailWithAttachment(String to, String subject, String htmlContent, String fileName,
                                            byte[] attachment, String contentType) {
        try {
            if (brevo.aktif()) {
                brevo.kirim(new BrevoApiClient.Surel(to, null, null, null, null, subject, htmlContent, null,
                        java.util.List.of(new BrevoApiClient.Lampiran(fileName, attachment))));
                log.info("HTML email with attachment {} sent via Brevo API to: {}", fileName, to);
                return;
            }
            MimeMessage message = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(mailConfig.getFrom(), "CS Annisa Online");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            helper.addAttachment(fileName, new org.springframework.core.io.ByteArrayResource(attachment), contentType);

            javaMailSender.send(message);
            log.info("HTML email with attachment {} sent successfully to: {}", fileName, to);
        } catch (Exception e) {
            log.error("Failed to send HTML email with attachment to: {}. Error: {}", to, e.getMessage(), e);
            throw new RuntimeException("Failed to send email", e);
        }
    }

    public void sendHtmlEmail(String to, String subject, String htmlContent) {
        try {
            if (brevo.aktif()) {
                brevo.kirim(new BrevoApiClient.Surel(to, null, null, null, null, subject, htmlContent, null, null));
                log.info("HTML email sent via Brevo API to: {}", to);
                return;
            }
            MimeMessage message = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(mailConfig.getFrom(), "CS Annisa Online");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            javaMailSender.send(message);
            log.info("HTML email sent successfully to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send HTML email to: {}. Error: {}", to, e.getMessage(), e);
            throw new RuntimeException("Failed to send email", e);
        }
    }

    /**
     * Build welcome email HTML content for new anggota
     *
     * @param nama            member name
     * @param npa             member NPA
     * @param pw              Wilayah name
     * @param pd              Daerah name
     * @param pc              Cabang name
     * @param registrationUrl registration URL
     * @return HTML email content
     */
    public String buildWelcomeEmailHtml(String nama, String npa, String pw, String pd, String pc,
                                        String registrationUrl) {
        return String.format("""
                <!DOCTYPE html>
                <html lang="id">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Selamat Datang di Annisa Online</title>
                </head>
                <body style="margin: 0; padding: 0; font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f5f5f5;">
                    <table width="100%%" cellpadding="0" cellspacing="0" style="background-color: #f5f5f5; padding: 20px;">
                        <tr>
                            <td align="center">
                                <table width="600" cellpadding="0" cellspacing="0" style="background-color: #ffffff; border-radius: 10px; overflow: hidden; box-shadow: 0 4px 6px rgba(0,0,0,0.1);">
                                    <!-- Header -->
                                    <tr>
                                        <td style="background: linear-gradient(135deg, #1e3a8a 0%%, #3b82f6 100%%); padding: 40px 30px; text-align: center;">
                                            <h1 style="color: #ffffff; margin: 0; font-size: 28px; font-weight: 600;">
                                                السَّلاَمُ عَلَيْكُمْ وَرَحْمَةُ اللهِ وَبَرَكَاتُهُ
                                            </h1>
                                            <p style="color: #e0e7ff; margin: 10px 0 0 0; font-size: 16px;">
                                                Assalamu'alaikum Warahmatullahi Wabarakatuh
                                            </p>
                                        </td>
                                    </tr>
                
                                    <!-- Content -->
                                    <tr>
                                        <td style="padding: 40px 30px;">
                                            <p style="color: #1f2937; font-size: 16px; line-height: 1.6; margin: 0 0 20px 0;">
                                                <strong>Bismillahirrahmaanirrahiim</strong>
                                            </p>
                
                                            <p style="color: #1f2937; font-size: 16px; line-height: 1.6; margin: 0 0 20px 0;">
                                                Ahlan wa sahlan, <strong>Ukhti %s</strong><br>
                                                NPA: <strong>%s</strong>
                                            </p>
                
                                            <p style="color: #1f2937; font-size: 16px; line-height: 1.6; margin: 0 0 20px 0;">
                                                <strong>Alhamdulillah</strong>, Anti telah berhasil terdaftar pada <strong>Sistem Annisa Online</strong> -
                                                Sistem Informasi Administrasi Pemudi Persis.
                                            </p>
                
                                            <p style="color: #059669; font-size: 16px; font-style: italic; margin: 0 0 30px 0;">
                                                Tabaarakallahu fiiki 🌸
                                            </p>
                
                                            <!-- Organizational Info -->
                                            <table width="100%%" cellpadding="0" cellspacing="0" style="background-color: #f0f9ff; border-radius: 8px; padding: 20px; margin: 0 0 30px 0;">
                                                <tr>
                                                    <td>
                                                        <h3 style="color: #1e3a8a; margin: 0 0 15px 0; font-size: 18px;">
                                                            🏢 Informasi Organisasi
                                                        </h3>
                                                        <p style="color: #1f2937; font-size: 14px; line-height: 1.8; margin: 0;">
                                                            📍 <strong>PW (Wilayah):</strong> %s<br>
                                                            📍 <strong>PD (Daerah):</strong> %s<br>
                                                            📍 <strong>PC (Cabang):</strong> %s
                                                        </p>
                                                    </td>
                                                </tr>
                                            </table>
                
                                            <!-- Account Info -->
                                            <table width="100%%" cellpadding="0" cellspacing="0" style="background-color: #fef3c7; border-radius: 8px; padding: 20px; margin: 0 0 30px 0;">
                                                <tr>
                                                    <td>
                                                        <h3 style="color: #92400e; margin: 0 0 15px 0; font-size: 18px;">
                                                            📱 Informasi Akun
                                                        </h3>
                                                        <p style="color: #1f2937; font-size: 14px; line-height: 1.8; margin: 0 0 15px 0;">
                                                            Untuk mengaktifkan akun Anti, silahkan klik tombol di bawah ini:
                                                        </p>
                                                        <div style="text-align: center; margin: 20px 0;">
                                                            <a href="%s" style="display: inline-block; background: linear-gradient(135deg, #1e3a8a 0%%, #3b82f6 100%%); color: #ffffff; text-decoration: none; padding: 15px 40px; border-radius: 6px; font-weight: 600; font-size: 16px;">
                                                                🔗 Aktivasi Akun Sekarang
                                                            </a>
                                                        </div>
                                                        <p style="color: #1f2937; font-size: 14px; line-height: 1.8; margin: 15px 0 0 0;">
                                                            <strong>ℹ️ Informasi Login:</strong><br>
                                                            Password akan dikirimkan secara terpisah atau hubungi Admin untuk mendapatkan informasi login.
                                                        </p>
                                                    </td>
                                                </tr>
                                            </table>
                
                                            <!-- Warning -->
                                            <div style="background-color: #fef2f2; border-left: 4px solid #dc2626; padding: 15px; border-radius: 4px; margin: 0 0 30px 0;">
                                                <p style="color: #991b1b; font-size: 14px; line-height: 1.6; margin: 0;">
                                                    ⚠️ <strong>Penting:</strong> Untuk keamanan, jangan membagikan informasi akun Anti kepada siapapun.
                                                </p>
                                            </div>
                
                                            <!-- Additional Info -->
                                            <table width="100%%" cellpadding="0" cellspacing="0" style="background-color: #f0fdf4; border-radius: 8px; padding: 20px; margin: 0 0 30px 0;">
                                                <tr>
                                                    <td>
                                                        <h3 style="color: #15803d; margin: 0 0 15px 0; font-size: 18px;">
                                                            🌐 Informasi Tambahan
                                                        </h3>
                                                        <p style="color: #1f2937; font-size: 14px; line-height: 1.8; margin: 0;">
                                                            🌐 <strong>Microsite:</strong> <a href="https://msha.ke/pemudipersis" style="color: #1e3a8a; text-decoration: none;">https://msha.ke/pemudipersis</a><br>
                                                            🏛️ <strong>Portal:</strong> <a href="https://persis.or.id/" style="color: #1e3a8a; text-decoration: none;">https://persis.or.id/</a>
                                                        </p>
                                                    </td>
                                                </tr>
                                            </table>
                
                                            <p style="color: #6b7280; font-size: 14px; line-height: 1.6; margin: 0 0 20px 0;">
                                                Jika mengalami kendala, silahkan hubungi Admin Annisa Online.
                                            </p>
                
                                            <p style="color: #059669; font-size: 14px; font-style: italic; line-height: 1.6; margin: 0;">
                                                <em>Jazakillahu khairan katsiran</em><br>
                                                <em>Semoga Allah memberkahi langkah dakwah kita semua</em>
                                            </p>
                                        </td>
                                    </tr>
                
                                    <!-- Footer -->
                                    <tr>
                                        <td style="background-color: #f9fafb; padding: 30px; text-align: center; border-top: 1px solid #e5e7eb;">
                                            <p style="color: #1e3a8a; font-weight: 600; font-size: 16px; margin: 0 0 5px 0;">
                                                وَالسَّلاَمُ عَلَيْكُمْ وَرَحْمَةُ اللهِ وَبَرَكَاتُهُ
                                            </p>
                                            <p style="color: #1f2937; font-weight: 600; margin: 15px 0 5px 0; font-size: 14px;">
                                                Admin Annisa Online
                                            </p>
                                            <p style="color: #6b7280; font-style: italic; margin: 0; font-size: 12px;">
                                                Pemudi Persis - Persatuan Islam
                                            </p>
                                        </td>
                                    </tr>
                                </table>
                            </td>
                        </tr>
                    </table>
                </body>
                </html>
                """, nama, npa, pw, pd, pc, registrationUrl);
    }
}

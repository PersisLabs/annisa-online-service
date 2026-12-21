package id.or.persis.pemudi.annisaservice.service.mail;

import id.or.persis.pemudi.annisaservice.util.StringUtil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 11.48
 */
public record MailMessageContent(@NotBlank String subject, @Email String from, @Email String replyTo,
                                 @NotBlank @Email String to, @Email String cc, @Email String bcc, String text) {
    public MailMessageContent() {
        this("Default email subject", StringUtil.convertToInternetAddress("pp.pemuda.persis@gmail.com"), null, StringUtil.convertToInternetAddress("pp.pemuda.persis@gmail.com"), null, null, "Sample text of MailMessageContent");
    }

    public MailMessageContent(@NotBlank String subject,
                              @Email String from,
                              @NotBlank @Email String to, String text) {
        this(subject, StringUtil.convertToInternetAddress(from), null, StringUtil.convertToInternetAddress(to), null, null, text);
    }

    public MailMessageContent(@NotBlank String subject,
                              @NotBlank @Email String to, String text) {
        this(subject, null, null, StringUtil.convertToInternetAddress(to), null, null, text);
    }
}


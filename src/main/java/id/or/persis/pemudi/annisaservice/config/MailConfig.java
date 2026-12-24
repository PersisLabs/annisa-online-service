package id.or.persis.pemudi.annisaservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 11.49
 */
@Data
@Configuration
@EnableConfigurationProperties
@ConfigurationProperties(prefix = "mail")
public class MailConfig {
    private static final int DEFAULT_SMTP_PORT = 587;

    private String host;
    private int port;
    private String username;
    private String password;
    private String from;
    /** API key Brevo; bila diisi email dikirim lewat Brevo API, bukan SMTP. */
    private String brevoApiKey;
    private String brevoApiUrl;

    @Bean
    public JavaMailSender javaMailSender() {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(host != null ? host : "smtp-relay.brevo.com");
        mailSender.setPort(port > 0 ? port : DEFAULT_SMTP_PORT);
        mailSender.setUsername(username);
        mailSender.setPassword(password);

        Properties props = mailSender.getJavaMailProperties();
        props.setProperty("mail.transport.protocol", "smtp");
        props.setProperty("mail.smtp.auth", "true");
        props.setProperty("mail.smtp.starttls.enable", "true");
        props.setProperty("mail.debug", "false");
        props.setProperty("mail.smtp.connectiontimeout", "5000");
        props.setProperty("mail.smtp.timeout", "5000");
        props.setProperty("mail.smtp.writetimeout", "5000");

        return mailSender;
    }
}

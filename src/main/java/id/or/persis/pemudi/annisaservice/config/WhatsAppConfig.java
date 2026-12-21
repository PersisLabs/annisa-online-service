package id.or.persis.pemudi.annisaservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for WhatsApp API integration
 * <p>
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 27/10/25
 * Time: 10.00
 */
@Data
@Configuration
@EnableConfigurationProperties
@ConfigurationProperties(prefix = "whatsapp")
public class WhatsAppConfig {
    private String apiUrl;
    private String token;
    private String imageUrl;
    private String delay;
    private String registrationUrl;
}

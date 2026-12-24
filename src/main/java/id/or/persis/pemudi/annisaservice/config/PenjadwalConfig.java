package id.or.persis.pemudi.annisaservice.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.15
 */

/** Mengaktifkan tugas terjadwal (mis. pelepasan kursi acara yang lewat tenggat bayar). */
@Configuration
@EnableScheduling
public class PenjadwalConfig {
}

package id.or.persis.pemudi.annisaservice.service.acara;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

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

/** Port perintah annisa:lepas-kursi-kedaluwarsa (tiap 15 menit). */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "annisa.penjadwal.aktif", havingValue = "true", matchIfMissing = true)
public class PenjadwalAcara {

    private final AcaraAdminService admin;

    @Scheduled(initialDelayString = "${annisa.penjadwal.tunda-awal-ms:60000}", fixedDelayString = "${annisa.penjadwal.kedaluwarsa-ms:900000}")
    public void lepasKursiKedaluwarsa() {
        for (JenisAcara j : JenisAcara.values()) {
            try {
                int n = admin.lepasKedaluwarsa(j);
                if (n > 0) {
                    log.info("{} pendaftar {} kedaluwarsa", n, j.slug);
                }
            } catch (Exception e) {
                log.error("Lepas kursi kedaluwarsa {} gagal: {}", j.slug, e.getMessage());
            }
        }
    }
}

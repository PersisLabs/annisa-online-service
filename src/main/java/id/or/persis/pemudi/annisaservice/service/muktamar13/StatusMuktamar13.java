package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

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

/** Status pendaftaran Muktamar XIII. Setelah muktamar usai pendaftaran ditutup; data tetap bisa dibuka sebagai arsip. */
@Component
public class StatusMuktamar13 {

    static final String PESAN_DITUTUP = "Pendaftaran Muktamar XIII sudah ditutup karena muktamar telah usai. Jazakillahu khairan atas partisipasinya.";

    private final boolean pendaftaranBuka;

    public StatusMuktamar13(@Value("${annisa.muktamar13.pendaftaran-buka:false}") boolean pendaftaranBuka) {
        this.pendaftaranBuka = pendaftaranBuka;
    }

    public boolean pendaftaranBuka() {
        return pendaftaranBuka;
    }

    public void pastikanBuka() {
        if (!pendaftaranBuka) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "PENDAFTARAN_DITUTUP", PESAN_DITUTUP);
        }
    }

    public record Status(boolean pendaftaranBuka, String pesan) {
    }

    public Status status() {
        return new Status(pendaftaranBuka, pendaftaranBuka ? null : PESAN_DITUTUP);
    }
}

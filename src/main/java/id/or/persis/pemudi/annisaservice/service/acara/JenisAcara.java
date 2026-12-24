package id.or.persis.pemudi.annisaservice.service.acara;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.springframework.http.HttpStatus;

import java.util.Locale;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.05
 */

/** Acara publik berkuota & berdaftar cadangan. */
public enum JenisAcara {
    SEMINAR("seminar", "t_seminar_registrasi"),
    TALKSHOW("talkshow", "t_talkshow_registrasi");

    public final String slug;
    final String tabel;

    JenisAcara(String slug, String tabel) {
        this.slug = slug;
        this.tabel = tabel;
    }

    public static JenisAcara dari(String slug) {
        try {
            return valueOf(slug.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "ACARA_TIDAK_ADA", "Acara tidak ditemukan.");
        }
    }
}

package id.or.persis.pemudi.annisaservice.service.acara;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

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

/**
 * Tanda tangan HMAC untuk tautan e-tiket & QR check-in. Nomor registrasi hanya 4 karakter sehingga mudah ditebak;
 * tanpa tanda yang sah, data peserta tidak dapat dilihat dan check-in tidak dapat dilakukan.
 */
@Component
public class TandaTiket {

    private final byte[] kunci;

    public TandaTiket(@Value("${jwt.secret}") String rahasia) {
        this.kunci = ("tiket-acara:" + rahasia).getBytes(StandardCharsets.UTF_8);
    }

    public String buat(JenisAcara j, String registrationId) {
        return buat(j.slug, registrationId);
    }

    public boolean sah(JenisAcara j, String registrationId, String tanda) {
        return sah(j.slug, registrationId, tanda);
    }

    /** slug: seminar, talkshow, atau funwalk. */
    public String buat(String slug, String registrationId) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(kunci, "HmacSHA256"));
            byte[] h = mac.doFinal((slug + ":" + registrationId).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(h).substring(0, 22);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean sah(String slug, String registrationId, String tanda) {
        return tanda != null && MessageDigest.isEqual(buat(slug, registrationId).getBytes(StandardCharsets.UTF_8),
                tanda.getBytes(StandardCharsets.UTF_8));
    }
}

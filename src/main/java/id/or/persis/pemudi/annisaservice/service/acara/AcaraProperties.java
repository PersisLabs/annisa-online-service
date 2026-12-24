package id.or.persis.pemudi.annisaservice.service.acara;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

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

/** Konfigurasi annisa.acara.&lt;slug&gt;: kuota, daftar cadangan, tenggat bayar & keterangan acara. */
@Data
@Component
@ConfigurationProperties(prefix = "annisa")
public class AcaraProperties {

    private Map<String, Info> acara = new LinkedHashMap<>();

    public Info info(JenisAcara j) {
        return info(j.slug);
    }

    public Info info(String slug) {
        Info i = acara.get(slug);
        return i != null ? i : new Info();
    }

    @Data
    public static class Info {
        private int kuota = 300;
        private int kuotaCadangan = 50;
        private int batasBayarJam = 48;
        private String nama = "";
        private String judul = "";
        private String tema = "";
        private String pengisi = "";
        private String waktu = "";
        private String tempat = "";
        private String emoji = "";
        /** URL templat e-syahadah (PNG/JPG 4500 px, kotak nama seperti templat seminar lama); kosong = tidak ada e-syahadah. */
        private String templatSyahadah = "";
    }
}

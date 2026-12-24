package id.or.persis.pemudi.annisaservice.service.muktamar13;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Locale;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.50
 */

/**
 * Kode tiket Muktamar XIII (port Muktamar13Tiket): 2 huruf jenis + 6 karakter acak, unik per tabel.
 * Tautan tiket & check-in memakai path yang sama dengan aplikasi lama supaya QR lama tetap terbaca.
 */
@Component
public class TiketMuktamar13 {

    public static final String PESERTA = "PS";
    public static final String PENINJAU = "PN";
    public static final String PENGGEMBIRA = "PG";
    public static final String UNDANGAN = "UD";
    public static final String PANITIA = "PT";
    public static final String TASYKIL_LHK = "LH";
    static final String KARAKTER = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";

    private final JdbcTemplate jdbc;
    private final String webUrl;
    private final SecureRandom acak = new SecureRandom();

    public TiketMuktamar13(JdbcTemplate jdbc, @Value("${annisa.web-url:https://annisaonline.id}") String webUrl) {
        this.jdbc = jdbc;
        this.webUrl = webUrl.replaceAll("/+$", "");
    }

    public String buatKode(String prefix, String tabel) {
        for (int n = 0; n < 50; n++) {
            StringBuilder sb = new StringBuilder(prefix);
            for (int i = 0; i < 6; i++) {
                sb.append(KARAKTER.charAt(acak.nextInt(KARAKTER.length())));
            }
            Integer ada = jdbc.queryForObject("select count(*) from " + tabel + " where kode_tiket = ?", Integer.class, sb.toString());
            if (ada == null || ada == 0) {
                return sb.toString();
            }
        }
        throw new IllegalStateException("Kode tiket gagal dibuat.");
    }

    /** Kode yang dinormalkan (huruf besar) bila formatnya sah, selain itu null. */
    public static String rapikan(String kode) {
        String k = kode == null ? "" : kode.strip().toUpperCase(Locale.ROOT);
        return k.matches("[A-Z0-9]{8}") ? k : null;
    }

    public String urlTiket(String kode) {
        return webUrl + "/muktamar13/tiket/" + kode;
    }

    public String urlCheckin(String kode) {
        return webUrl + "/muktamar13/checkin/" + kode;
    }
}

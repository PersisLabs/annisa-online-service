package id.or.persis.pemudi.annisaservice.service.mail;

import com.fasterxml.jackson.databind.ObjectMapper;
import id.or.persis.pemudi.annisaservice.config.MailConfig;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

/**
 * Brevo Transactional Email API (POST /v3/smtp/email, header api-key). Dipakai bila BREVO_API_KEY diisi;
 * lewat HTTPS 443 sehingga tidak terkena blokir port SMTP. API key tidak pernah ditulis ke log.
 */
@Log4j2
@Component
public class BrevoApiClient {

    static final String NAMA_PENGIRIM = "CS Annisa Online";

    /** Satu lampiran. */
    public record Lampiran(String nama, byte[] isi) {
    }

    /** Isi email; html atau teks salah satu wajib. */
    public record Surel(String ke, String cc, String bcc, String balasKe, String dari, String judul, String html, String teks, List<Lampiran> lampiran) {
    }

    private final MailConfig config;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public BrevoApiClient(MailConfig config) {
        this.config = config;
        log.info(aktif() ? "Email dikirim lewat Brevo API" : "BREVO_API_KEY kosong: email dikirim lewat SMTP {}", config.getHost());
    }

    public boolean aktif() {
        return StringUtils.hasText(config.getBrevoApiKey());
    }

    public void kirim(Surel s) {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url()))
                .timeout(Duration.ofSeconds(20))
                .header("api-key", config.getBrevoApiKey().strip())
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(muatan(s)))
                .build();
        HttpResponse<String> res;
        try {
            res = http.send(req, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IllegalStateException("Brevo API tidak dapat dihubungi: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Pengiriman email dibatalkan", e);
        }
        if (res.statusCode() / 100 != 2) {
            String body = res.body() == null ? "" : res.body();
            throw new IllegalStateException("Brevo API menolak (HTTP " + res.statusCode() + "): " + (body.length() > 300 ? body.substring(0, 300) : body));
        }
    }

    String url() {
        return StringUtils.hasText(config.getBrevoApiUrl()) ? config.getBrevoApiUrl().strip() : "https://api.brevo.com/v3/smtp/email";
    }

    String muatan(Surel s) {
        Map<String, Object> m = new LinkedHashMap<>();
        Map<String, Object> dari = alamat(StringUtils.hasText(s.dari()) ? s.dari() : config.getFrom());
        dari.putIfAbsent("name", NAMA_PENGIRIM);
        m.put("sender", dari);
        m.put("to", daftar(s.ke()));
        if (StringUtils.hasText(s.cc())) {
            m.put("cc", daftar(s.cc()));
        }
        if (StringUtils.hasText(s.bcc())) {
            m.put("bcc", daftar(s.bcc()));
        }
        if (StringUtils.hasText(s.balasKe())) {
            m.put("replyTo", alamat(s.balasKe()));
        }
        m.put("subject", s.judul());
        if (StringUtils.hasText(s.html())) {
            m.put("htmlContent", s.html());
        } else {
            m.put("textContent", s.teks() == null ? "" : s.teks());
        }
        if (s.lampiran() != null && !s.lampiran().isEmpty()) {
            List<Map<String, Object>> l = new ArrayList<>();
            for (Lampiran a : s.lampiran()) {
                l.add(Map.of("name", a.nama(), "content", Base64.getEncoder().encodeToString(a.isi())));
            }
            m.put("attachment", l);
        }
        try {
            return json.writeValueAsString(m);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** "Nama <email>" atau "email" → {email, name?}. */
    static Map<String, Object> alamat(String a) {
        Map<String, Object> m = new LinkedHashMap<>();
        try {
            InternetAddress ia = new InternetAddress(a.strip(), false);
            m.put("email", ia.getAddress());
            if (StringUtils.hasText(ia.getPersonal())) {
                m.put("name", ia.getPersonal());
            }
        } catch (AddressException e) {
            m.put("email", a.strip());
        }
        return m;
    }

    static List<Map<String, Object>> daftar(String alamatKoma) {
        List<Map<String, Object>> l = new ArrayList<>();
        for (String a : alamatKoma.split(",")) {
            if (StringUtils.hasText(a)) {
                l.add(alamat(a));
            }
        }
        return l;
    }
}

package id.or.persis.pemudi.annisaservice.service.publik;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 05.39
 */

/**
 * Pelindung endpoint publik: honeypot, batas permintaan per IP (jendela geser di memori), dan reCAPTCHA v3
 * (skor minimal seperti aplikasi lama, 0,5). reCAPTCHA nonaktif bila secret kosong (mis. uji lokal).
 */
@Slf4j
@Component
public class PenjagaPublik {

    static final Duration JENDELA = Duration.ofMinutes(15);

    private final String secret;
    private final int batasKirim;
    private final int batasCek;
    private final double skorMinimal;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final Map<String, Deque<Long>> catatan = new ConcurrentHashMap<>();

    public PenjagaPublik(@Value("${annisa.recaptcha.secret:}") String secret,
                         @Value("${annisa.publik.batas-kirim:10}") int batasKirim,
                         @Value("${annisa.publik.batas-cek:30}") int batasCek,
                         @Value("${annisa.recaptcha.skor-minimal:0.5}") double skorMinimal) {
        this.secret = secret == null ? "" : secret.trim();
        this.batasKirim = batasKirim;
        this.batasCek = batasCek;
        this.skorMinimal = skorMinimal;
        if (this.secret.isEmpty()) {
            log.warn("RECAPTCHA_SECRET kosong: verifikasi reCAPTCHA formulir publik dinonaktifkan");
        }
    }

    /** Untuk pengiriman formulir: honeypot, batas per IP, lalu reCAPTCHA. */
    public void periksaKirim(String ip, String captcha, String honeypot) {
        if (honeypot != null && !honeypot.isBlank()) {
            log.warn("Honeypot terisi dari {}", ip);
            throw new BusinessException(HttpStatus.BAD_REQUEST, "DITOLAK", "Permintaan ditolak.");
        }
        batasi("kirim:" + ip, batasKirim);
        verifikasi(captcha, ip);
    }

    public void periksaCek(String ip) {
        batasi("cek:" + ip, batasCek);
    }

    /** Batas per identitas (mis. permintaan tautan untuk satu NPA/email), di luar batas per IP. */
    public void periksaKunci(String kunci, int batas) {
        batasi("kunci:" + kunci, batas);
    }

    void batasi(String kunci, int batas) {
        long kini = System.currentTimeMillis();
        long batasLama = kini - JENDELA.toMillis();
        Deque<Long> q = catatan.computeIfAbsent(kunci, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst() < batasLama) {
                q.pollFirst();
            }
            if (q.size() >= batas) {
                throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "TERLALU_SERING",
                        "Terlalu banyak percobaan. Silakan coba lagi beberapa menit lagi.");
            }
            q.addLast(kini);
        }
        if (catatan.size() > 10_000) {
            catatan.entrySet().removeIf(e -> e.getValue().isEmpty() || e.getValue().peekLast() < batasLama);
        }
    }

    void verifikasi(String token, String ip) {
        if (secret.isEmpty()) {
            return;
        }
        if (token == null || token.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CAPTCHA_WAJIB", "Verifikasi keamanan belum selesai. Muat ulang halaman lalu kirim lagi.");
        }
        try {
            String body = "secret=" + URLEncoder.encode(secret, StandardCharsets.UTF_8) + "&response="
                    + URLEncoder.encode(token, StandardCharsets.UTF_8) + "&remoteip=" + URLEncoder.encode(ip, StandardCharsets.UTF_8);
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create("https://www.google.com/recaptcha/api/siteverify"))
                    .timeout(Duration.ofSeconds(10)).header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
            JsonNode n = json.readTree(r.body());
            double skor = n.path("score").asDouble(0);
            if (!n.path("success").asBoolean(false) || skor < skorMinimal) {
                log.info("reCAPTCHA ditolak dari {}: skor {} galat {}", ip, skor, n.path("error-codes"));
                throw new BusinessException(HttpStatus.BAD_REQUEST, "CAPTCHA_GAGAL",
                        "Verifikasi keamanan gagal atau kedaluwarsa. Muat ulang halaman lalu kirim lagi.");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.error("reCAPTCHA tidak dapat diverifikasi: {}", e.getMessage());
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "CAPTCHA_TIDAK_TERSEDIA",
                    "Verifikasi keamanan sedang tidak dapat dihubungi. Silakan coba lagi.");
        }
    }
}

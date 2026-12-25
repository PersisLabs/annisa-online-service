package id.or.persis.pemudi.annisaservice.service.analytics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.auth.oauth2.GoogleCredentials;
import id.or.persis.pemudi.annisaservice.dto.analytics.AnalyticsDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.util.Akses;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 25/12/26
 * Time: 07.33
 */

/**
 * Laporan Google Analytics 4 lewat Data API {@code runReport} (pengganti spatie/laravel-analytics di Laravel):
 * total pengguna & tayangan, tren harian, halaman terpopuler, referrer, pengguna baru vs kembali, dan browser.
 * Hasil di-cache per rentang hari. Kredensial service account hanya dipakai untuk token, tidak pernah dicatat.
 */
@Log4j2
@Service
public class AnalyticsService {

    static final String IZIN = "analytics.read";
    static final Set<Integer> RENTANG = Set.of(7, 30, 90);
    private static final String SCOPE = "https://www.googleapis.com/auth/analytics.readonly";

    private final String propertyId;
    private final String kredensial;
    private final Duration umurCache;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final Map<Integer, Simpanan> cache = new ConcurrentHashMap<>();
    private GoogleCredentials credentials;

    private record Simpanan(AnalyticsDto isi, LocalDateTime sampai) {
    }

    public AnalyticsService(@Value("${analytics.property-id:}") String propertyId,
                            @Value("${analytics.credentials:}") String kredensial,
                            @Value("${analytics.cache-menit:60}") long cacheMenit) {
        this.propertyId = propertyId == null ? "" : propertyId.trim().replaceFirst("^properties/", "");
        this.kredensial = kredensial == null ? "" : kredensial.trim();
        this.umurCache = Duration.ofMinutes(Math.max(cacheMenit, 0));
    }

    public boolean aktif() {
        return !propertyId.isEmpty() && !kredensial.isEmpty();
    }

    public AnalyticsDto ringkasan(Jwt jwt, int hari) {
        Akses.wajib(jwt, IZIN);
        if (!RENTANG.contains(hari)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "RENTANG_TIDAK_VALID", "Rentang hari harus 7, 30, atau 90.");
        }
        if (!aktif()) {
            return AnalyticsDto.nonaktif(hari, "Google Analytics belum dikonfigurasi (ANALYTICS_PROPERTY_ID & ANALYTICS_CREDENTIALS).");
        }
        Simpanan s = cache.get(hari);
        if (s != null && LocalDateTime.now().isBefore(s.sampai())) {
            return s.isi();
        }
        AnalyticsDto baru = ambil(hari);
        cache.put(hari, new Simpanan(baru, LocalDateTime.now().plus(umurCache)));
        return baru;
    }

    private AnalyticsDto ambil(int hari) {
        String awal = hari + "daysAgo";
        List<Map<String, Object>> total = laporan(awal, List.of(), List.of("activeUsers", "screenPageViews"), null, 1);
        List<Map<String, Object>> harian = laporan(awal, List.of("date"), List.of("activeUsers", "screenPageViews"), "date:asc", 400);
        harian.forEach(m -> m.put("date", tanggal((String) m.get("date"))));
        return new AnalyticsDto(true, null, hari, LocalDateTime.now().withNano(0).toString(),
                total.isEmpty() ? 0 : (long) total.getFirst().getOrDefault("activeUsers", 0L),
                total.isEmpty() ? 0 : (long) total.getFirst().getOrDefault("screenPageViews", 0L),
                harian,
                laporan(awal, List.of("pageTitle", "pagePath"), List.of("activeUsers", "screenPageViews"), "screenPageViews:desc", 20),
                laporan(awal, List.of("pageReferrer"), List.of("screenPageViews"), "screenPageViews:desc", 20),
                laporan(awal, List.of("newVsReturning"), List.of("activeUsers"), "activeUsers:desc", 10),
                laporan(awal, List.of("browser"), List.of("screenPageViews"), "screenPageViews:desc", 10));
    }

    /** Satu {@code runReport}; baris → map dimensi (teks) & metrik (long). */
    List<Map<String, Object>> laporan(String awal, List<String> dimensi, List<String> metrik, String urut, int batas) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dateRanges", List.of(Map.of("startDate", awal, "endDate", "today")));
        body.put("dimensions", dimensi.stream().map(d -> Map.of("name", d)).toList());
        body.put("metrics", metrik.stream().map(m -> Map.of("name", m)).toList());
        if (urut != null) {
            String[] u = urut.split(":");
            boolean metrikUrut = metrik.contains(u[0]);
            body.put("orderBys", List.of(Map.of(metrikUrut ? "metric" : "dimension",
                    metrikUrut ? Map.of("metricName", u[0]) : Map.of("dimensionName", u[0]), "desc", "desc".equals(u[1]))));
        }
        body.put("limit", batas);
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(
                            "https://analyticsdata.googleapis.com/v1beta/properties/" + propertyId + ":runReport"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + token())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() / 100 != 2) {
                log.warn("GA4 runReport gagal: HTTP {}", res.statusCode());
                throw gagal();
            }
            return baris(json.readTree(res.body()), dimensi, metrik);
        } catch (IOException e) {
            log.warn("GA4 runReport gagal: {}", e.getMessage());
            throw gagal();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw gagal();
        }
    }

    static List<Map<String, Object>> baris(JsonNode res, List<String> dimensi, List<String> metrik) {
        List<Map<String, Object>> hasil = new ArrayList<>();
        for (JsonNode r : res.path("rows")) {
            Map<String, Object> m = new LinkedHashMap<>();
            for (int i = 0; i < dimensi.size(); i++) {
                m.put(dimensi.get(i), r.path("dimensionValues").path(i).path("value").asText(""));
            }
            for (int i = 0; i < metrik.size(); i++) {
                m.put(metrik.get(i), r.path("metricValues").path(i).path("value").asLong(0));
            }
            hasil.add(m);
        }
        return hasil;
    }

    /** 20261225 → 2026-12-25. */
    static String tanggal(String v) {
        return v != null && v.length() == 8 ? v.substring(0, 4) + "-" + v.substring(4, 6) + "-" + v.substring(6) : v;
    }

    private synchronized String token() throws IOException {
        if (credentials == null) {
            String isi = kredensial.startsWith("{") ? kredensial
                    : new String(Base64.getDecoder().decode(kredensial), StandardCharsets.UTF_8);
            credentials = GoogleCredentials.fromStream(new ByteArrayInputStream(isi.getBytes(StandardCharsets.UTF_8)))
                    .createScoped(SCOPE);
        }
        credentials.refreshIfExpired();
        return credentials.getAccessToken().getTokenValue();
    }

    private static BusinessException gagal() {
        return new BusinessException(HttpStatus.BAD_GATEWAY, "ANALYTICS_GAGAL",
                "Data Google Analytics belum bisa diambil. Coba lagi beberapa saat lagi.");
    }
}

package id.or.persis.pemudi.annisaservice.service.analytics;

import com.fasterxml.jackson.databind.ObjectMapper;
import id.or.persis.pemudi.annisaservice.dto.analytics.AnalyticsDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
class AnalyticsServiceTest {

    private static Jwt jwt(List<String> roles, List<String> perms) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0002")
                .claim("roles", roles).claim("permissions", perms).build();
    }

    @Test
    void tanpaIzinDitolakDanTanpaKonfigurasiNonaktif() {
        AnalyticsService s = new AnalyticsService("", "", 60);
        assertThatThrownBy(() -> s.ringkasan(jwt(List.of("admin_pw"), List.of("dashboard.read")), 30))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        AnalyticsDto d = s.ringkasan(jwt(List.of("admin_pp"), List.of("analytics.read")), 30);
        assertThat(d.aktif()).isFalse();
        assertThat(d.harian()).isEmpty();
        assertThat(s.ringkasan(jwt(List.of("superadmin"), List.of()), 7).aktif()).isFalse();
    }

    @Test
    void rentangSelain7_30_90Ditolak() {
        AnalyticsService s = new AnalyticsService("123", "{}", 60);
        assertThatThrownBy(() -> s.ringkasan(jwt(List.of("superadmin"), List.of()), 365)).hasMessageContaining("7, 30, atau 90");
    }

    @Test
    void barisRunReportDanTanggalDiubah() throws Exception {
        var res = new ObjectMapper().readTree("""
                {"rows":[{"dimensionValues":[{"value":"Dashboard"},{"value":"/dashboard"}],
                          "metricValues":[{"value":"12"},{"value":"40"}]}]}""");
        List<Map<String, Object>> b = AnalyticsService.baris(res, List.of("pageTitle", "pagePath"), List.of("activeUsers", "screenPageViews"));
        assertThat(b).containsExactly(Map.of("pageTitle", "Dashboard", "pagePath", "/dashboard", "activeUsers", 12L, "screenPageViews", 40L));
        assertThat(AnalyticsService.baris(new ObjectMapper().readTree("{}"), List.of("date"), List.of("activeUsers"))).isEmpty();
        assertThat(AnalyticsService.tanggal("20261225")).isEqualTo("2026-12-25");
    }
}

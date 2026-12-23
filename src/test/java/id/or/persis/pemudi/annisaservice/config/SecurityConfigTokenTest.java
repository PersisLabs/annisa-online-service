package id.or.persis.pemudi.annisaservice.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 06.12
 */
class SecurityConfigTokenTest {

    static MockHttpServletRequest req(String method, String path) {
        MockHttpServletRequest r = new MockHttpServletRequest(method, path);
        r.addHeader("Authorization", "Bearer token.basi.uji");
        return r;
    }

    @Test
    void tokenDiabaikanDiEndpointPublik() {
        BearerTokenResolver r = SecurityConfig.tokenKecualiPublik();
        assertThat(r.resolve(req("GET", "/api/v1/jamiyyah/pc"))).isNull();
        assertThat(r.resolve(req("GET", "/api/v1/wilayah/provinsi"))).isNull();
        assertThat(r.resolve(req("POST", "/api/v1/publik/pramaruf"))).isNull();
        assertThat(r.resolve(req("POST", "/api/v1/auth/login"))).isNull();
    }

    @Test
    void tokenTetapDibacaDiEndpointLain() {
        BearerTokenResolver r = SecurityConfig.tokenKecualiPublik();
        assertThat(r.resolve(req("POST", "/api/v1/jamiyyah/pc"))).isEqualTo("token.basi.uji");
        assertThat(r.resolve(req("GET", "/api/v1/caang"))).isEqualTo("token.basi.uji");
    }
}

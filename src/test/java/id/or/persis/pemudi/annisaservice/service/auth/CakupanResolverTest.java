package id.or.persis.pemudi.annisaservice.service.auth;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 04.50
 */
class CakupanResolverTest {

    private static final CakupanResolver.Asal ASAL = new CakupanResolver.Asal(
            "99.0001", "PW01", "Wilayah Uji", "PD01", "Daerah Uji", "PC01", "Cabang Uji", "PJ01", "Jamaah Uji");

    @ParameterizedTest
    @CsvSource({
            "superadmin, PP", "admin_pp, PP", "tasykil_pp, PP",
            "admin_pw, PW", "tasykil_pw, PW", "admin_pd, PD", "tasykil_pd, PD",
            "admin_pc, PC", "tasykil_pc, PC", "admin_pj, PJ", "tasykil_pj, PJ",
            "anggota, ANGGOTA", "tasykil_lhk, ANGGOTA"
    })
    void tingkatPerRole(String role, String tingkat) {
        assertThat(CakupanResolver.tingkat(List.of(role))).isEqualTo(tingkat);
    }

    @Test
    void beberapaRoleMemakaiYangPalingLuas() {
        assertThat(CakupanResolver.tingkat(List.of("anggota", "admin_pc", "tasykil_pw"))).isEqualTo("PW");
        assertThat(CakupanResolver.tingkat(List.of())).isEqualTo("ANGGOTA");
    }

    @Test
    void ppTanpaBatasWilayah() {
        CakupanWilayah c = CakupanResolver.resolve(List.of("superadmin"), ASAL);
        assertThat(c.getTingkat()).isEqualTo("PP");
        assertThat(c.getPw()).isNull();
        assertThat(c.getNpa()).isNull();
    }

    @Test
    void pdMembawaPwDanPdSaja() {
        CakupanWilayah c = CakupanResolver.resolve(List.of("admin_pd"), ASAL);
        assertThat(c.getPw()).isEqualTo("PW01");
        assertThat(c.getPd()).isEqualTo("PD01");
        assertThat(c.getNamaPd()).isEqualTo("Daerah Uji");
        assertThat(c.getPc()).isNull();
        assertThat(c.getPj()).isNull();
    }

    @Test
    void pjMembawaSemuaTingkat() {
        CakupanWilayah c = CakupanResolver.resolve(List.of("admin_pj"), ASAL);
        assertThat(c.getPc()).isEqualTo("PC01");
        assertThat(c.getPj()).isEqualTo("PJ01");
        assertThat(c.getNamaPj()).isEqualTo("Jamaah Uji");
    }

    @Test
    void anggotaHanyaDataPribadi() {
        CakupanWilayah c = CakupanResolver.resolve(List.of("anggota"), ASAL);
        assertThat(c.getTingkat()).isEqualTo("ANGGOTA");
        assertThat(c.getNpa()).isEqualTo("99.0001");
        assertThat(c.getPw()).isNull();
    }
}

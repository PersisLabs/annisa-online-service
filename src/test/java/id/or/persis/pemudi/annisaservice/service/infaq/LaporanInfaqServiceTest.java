package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.infaq.LaporanInfaqDto;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.infaq.InfaqService.DataAnggota;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.Terikat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.when;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 16.00
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LaporanInfaqServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    CakupanAnggota cakupan;
    @Mock
    InfaqService infaq;
    @InjectMocks
    LaporanInfaqService service;

    private static final YearMonth JAN = YearMonth.of(2027, 1);
    private static final DataAnggota A1 = new DataAnggota("a1", "27.0001", "Fulanah Contoh", null, StatusAktif.ACTIVE,
            LocalDate.of(2027, 1, 1), "PW001", "PD001", "PC001", "Jawa Contoh", "Kota Contoh", "Andir Contoh");
    private static final DataAnggota A2 = new DataAnggota("a2", "27.0002", "Hasanah Contoh", null, StatusAktif.ACTIVE,
            LocalDate.of(2027, 1, 1), "PW002", "PD002", "PC002", "Banten Contoh", "Serang Contoh", "Ciruas Contoh");

    private static Jwt pelapor() {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0099")
                .claim("roles", List.of("bendahara_pp")).claim("permissions", List.of("infaq.report")).build();
    }

    @BeforeEach
    void siapkan() {
        when(cakupan.dari(any())).thenReturn(CakupanWilayah.builder().tingkat("PP").build());
        when(jdbc.query(startsWith(InfaqService.SELECT_ANGGOTA), eq(InfaqService.ANGGOTA), any(Object[].class))).thenReturn(List.of(A1, A2));
        when(infaq.tarifKalkulator()).thenReturn(List.of(new KalkulatorInfaq.Tarif(JAN, 15_000)));
        when(infaq.semuaJeda()).thenReturn(Map.of());
        when(infaq.semuaAlokasi()).thenReturn(Map.of(
                "a1", Map.of(JAN, new Terikat(1, "INF-1", "TERVERIFIKASI"), JAN.plusMonths(1), new Terikat(2, "INF-2", "MENUNGGU")),
                "a2", Map.of(JAN, new Terikat(3, "INF-3", "TERVERIFIKASI"))));
    }

    @Test
    void rekapPerBulanDanPerWilayah() {
        LaporanInfaqDto l = service.laporan(pelapor(), 2027, null, null, null);

        assertThat(l.tingkatRekap()).isEqualTo("PW");
        LaporanInfaqDto.Bulan jan = l.bulan().getFirst();
        assertThat(jan.periode()).isEqualTo("2027-01");
        assertThat(jan.lunas()).isEqualTo(30_000);
        assertThat(l.bulan().get(1).menunggu()).isEqualTo(15_000);
        assertThat(l.ringkasan().lunas()).isEqualTo(30_000);
        assertThat(l.ringkasan().wajib()).isEqualTo(2);
        assertThat(l.wilayah()).extracting(LaporanInfaqDto.Wilayah::nama).containsExactly("Banten Contoh", "Jawa Contoh");
        assertThat(l.wilayah().get(1).menunggu()).isEqualTo(15_000);
    }

    @Test
    void tanpaIzinLaporanDitolak() {
        Jwt anggota = Jwt.withTokenValue("t").header("alg", "HS256").subject("27.0001")
                .claim("roles", List.of("anggota")).claim("permissions", List.of("infaq.read")).build();
        assertThatThrownBy(() -> service.laporan(anggota, 2027, null, null, null)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void tahunDiLuarRentangDitolak() {
        assertThatThrownBy(() -> service.laporan(pelapor(), 2020, null, null, null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void eksporMenghasilkanExcel() {
        byte[] x = service.ekspor(pelapor(), 2027, null, null, null);
        assertThat(x[0]).isEqualTo((byte) 'P');
        assertThat(x[1]).isEqualTo((byte) 'K');
    }

    @Test
    void tingkatRekapSatuTingkatDiBawah() {
        CakupanWilayah pp = CakupanWilayah.builder().tingkat("PP").build();
        assertThat(LaporanInfaqService.tingkatRekap(pp, null, null, null)).isEqualTo("PW");
        assertThat(LaporanInfaqService.tingkatRekap(pp, "PW001", null, null)).isEqualTo("PD");
        assertThat(LaporanInfaqService.tingkatRekap(pp, "PW001", "PD001", null)).isEqualTo("PC");
        assertThat(LaporanInfaqService.tingkatRekap(CakupanWilayah.builder().tingkat("PW").pw("PW001").build(), null, null, null))
                .isEqualTo("PD");
        assertThat(LaporanInfaqService.tingkatRekap(CakupanWilayah.builder().tingkat("PC").pc("PC001").build(), null, null, null))
                .isEqualTo("PC");
    }

    @Test
    void auditDiLuarPpHanyaPembayaranDalamCakupan() {
        List<Object> isi = new ArrayList<>();
        assertThat(LaporanInfaqService.cakupanAuditSql(CakupanWilayah.builder().tingkat("PP").build(), isi)).isEmpty();
        assertThat(LaporanInfaqService.cakupanAuditSql(CakupanWilayah.builder().tingkat("PD").pd("PD001").build(), isi))
                .isEqualTo(" and p.kd_pd = ?");
        assertThat(isi).containsExactly("PD001");
    }

    @Test
    void aksiAuditTidakDikenalDitolak() {
        assertThatThrownBy(() -> service.audit(pelapor(), "HAPUS", null, 0, 20))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    @SuppressWarnings("unchecked")
    void sqlAuditTersusunDenganSpasi() {
        org.mockito.ArgumentCaptor<String> sql = org.mockito.ArgumentCaptor.forClass(String.class);
        when(jdbc.queryForObject(sql.capture(), eq(Long.class), any(Object[].class))).thenReturn(0L);
        service.audit(pelapor(), null, null, 0, 20);
        org.mockito.Mockito.verify(jdbc).query(sql.capture(), any(org.springframework.jdbc.core.RowMapper.class), any(Object[].class));
        assertThat(sql.getAllValues()).allSatisfy(q -> assertThat(q).contains(" from t_infaq_audit au ").doesNotContain("olehfrom"));
    }
}

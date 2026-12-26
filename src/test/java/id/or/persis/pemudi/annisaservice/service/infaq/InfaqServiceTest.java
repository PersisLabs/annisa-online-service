package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.infaq.JedaInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.KewajibanInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.TarifInfaqDto;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Cabang;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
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
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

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
 * Time: 12.12
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InfaqServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    AnggotaRepository repo;
    @Mock
    CakupanAnggota cakupan;
    @InjectMocks
    InfaqService service;

    private Anggota anggota;

    private static Jwt jwt(String npa, List<String> roles, List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject(npa)
                .claim("roles", roles).claim("permissions", permissions).build();
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void siapkan() {
        anggota = new Anggota();
        anggota.setId("a1");
        anggota.setNpa("27.0001");
        anggota.setNama("Fulanah Contoh");
        anggota.setStatusAktif(StatusAktif.ACTIVE);
        anggota.setTanggalMulaiInfaq(LocalDate.of(2027, 1, 1));
        anggota.setPc(Cabang.builder().kdPc("PC002").kdPd("PD001").build());
        when(repo.findByNpaAndDeletedAtIsNull("27.0001")).thenReturn(Optional.of(anggota));
        when(jdbc.query(startsWith("select id, nominal"), any(RowMapper.class)))
                .thenReturn(List.of(new TarifInfaqDto(1, 20_000, LocalDate.of(2027, 1, 1), "Infaq anggota bulanan")));
        when(jdbc.query(startsWith("select id, mulai"), any(RowMapper.class), eq("a1"))).thenReturn(List.of());
    }

    @Test
    void anggotaMelihatKewajibanSendiriTanpaIzin() {
        YearMonth sampai = AturanInfaq.bulanIni().plusMonths(12);
        KewajibanInfaqDto d = service.kewajiban(jwt("27.0001", List.of("anggota"), List.of()), "27.0001", sampai);
        assertThat(d.wajib()).isTrue();
        assertThat(d.tanggalMulai()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(d.totalNominal()).isEqualTo(d.totalBulan() * 20_000L);
        if (!sampai.isBefore(YearMonth.of(2027, 1))) {
            assertThat(d.bulan().getFirst().periode()).isEqualTo("2027-01");
        }
    }

    @Test
    void jedaMengurangiBulanWajib() {
        when(jdbc.query(startsWith("select id, mulai"), any(RowMapper.class), eq("a1")))
                .thenReturn(List.of(new JedaInfaqDto(9, LocalDate.of(2027, 1, 1), null, "Status MENINGGAL")));
        KewajibanInfaqDto d = service.kewajiban(jwt("27.0001", List.of("anggota"), List.of()), "27.0001",
                AturanInfaq.bulanIni().plusMonths(12));
        assertThat(d.bulan()).isEmpty();
        assertThat(d.jeda()).hasSize(1);
    }

    @Test
    void penggunaLainTanpaIzinDitolak() {
        assertThatThrownBy(() -> service.kewajiban(jwt("21.0002", List.of("anggota"), List.of()), "27.0001", null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void bendaharaDiLuarCakupanDitolak() {
        when(cakupan.dari(any())).thenReturn(CakupanWilayah.builder().tingkat("PC").pc("PC009").build());
        assertThatThrownBy(() -> service.kewajiban(jwt("21.0002", List.of("bendahara_pc"), List.of("infaq.read")), "27.0001", null))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void bendaharaDalamCakupanBoleh() {
        when(cakupan.dari(any())).thenReturn(CakupanWilayah.builder().tingkat("PC").pc("PC002").build());
        KewajibanInfaqDto d = service.kewajiban(jwt("21.0002", List.of("bendahara_pc"), List.of("infaq.read")), "27.0001", null);
        assertThat(d.npa()).isEqualTo("27.0001");
    }

    @Test
    void pratinjauLebihDari12BulanDitolak() {
        assertThatThrownBy(() -> service.kewajiban(jwt("27.0001", List.of("anggota"), List.of()), "27.0001",
                AturanInfaq.bulanIni().plusMonths(13)))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
}

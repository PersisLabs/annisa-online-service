package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.infaq.DaftarTagihanDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.JedaInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.KartuInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.KewajibanInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.TarifInfaqDto;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.infaq.InfaqService.DataAnggota;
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
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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
    CakupanAnggota cakupan;
    @InjectMocks
    InfaqService service;

    private static final DataAnggota FULANAH = new DataAnggota("a1", "27.0001", "Fulanah Contoh", "default.png",
            StatusAktif.ACTIVE, LocalDate.of(2027, 1, 1), "PW001", "PD001", "PC002", "Jawa Barat", "Bandung", "Andir");

    private static Jwt jwt(String npa, List<String> roles, List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject(npa)
                .claim("roles", roles).claim("permissions", permissions).build();
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void siapkan() {
        when(jdbc.query(eq(InfaqService.SELECT_ANGGOTA + " and a.npa = ?"), any(RowMapper.class), eq("27.0001")))
                .thenReturn(List.of(FULANAH));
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
    @SuppressWarnings("unchecked")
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
        assertThatThrownBy(() -> service.kartu(jwt("21.0002", List.of("bendahara_pc"), List.of("infaq.read")), "27.0001"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void kartuMenampilkanBulanSampaiBatasDiMuka() {
        when(cakupan.dari(any())).thenReturn(CakupanWilayah.builder().tingkat("PC").pc("PC002").build());
        KartuInfaqDto k = service.kartu(jwt("21.0002", List.of("bendahara_pc"), List.of("infaq.read")), "27.0001");
        YearMonth batas = AturanInfaq.bulanIni().plusMonths(12);
        assertThat(k.batasBayarDiMuka()).isEqualTo(batas.toString());
        assertThat(k.tarifBerlaku()).isEqualTo(20_000);
        assertThat(k.bulan()).allMatch(b -> "TUNGGAK".equals(b.status()) || "MENDATANG".equals(b.status()));
        assertThat(k.ringkasan().bisaDibayar()).isEqualTo(k.bulan().size());
        if (!batas.isBefore(YearMonth.of(2027, 1))) {
            assertThat(k.bulan().getLast().periode()).isEqualTo(batas.toString());
        }
    }

    @Test
    void pratinjauLebihDari12BulanDitolak() {
        assertThatThrownBy(() -> service.kewajiban(jwt("27.0001", List.of("anggota"), List.of()), "27.0001",
                AturanInfaq.bulanIni().plusMonths(13)))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    @SuppressWarnings("unchecked")
    void tagihanMemfilterCakupanStatusDanHalaman() {
        when(cakupan.dari(any())).thenReturn(CakupanWilayah.builder().tingkat("PC").pc("PC002").build());
        DataAnggota meninggal = new DataAnggota("a2", "27.0002", "Hasanah Contoh", "default.png", StatusAktif.MENINGGAL,
                LocalDate.of(2027, 1, 1), "PW001", "PD001", "PC002", null, null, null);
        List<Object[]> argumen = new ArrayList<>();
        when(jdbc.query(startsWith(InfaqService.SELECT_ANGGOTA), any(RowMapper.class), any(Object[].class))).thenAnswer(i -> {
            argumen.add(java.util.Arrays.copyOfRange(i.getArguments(), 2, i.getArguments().length));
            return List.of(FULANAH, meninggal);
        });
        when(jdbc.queryForObject(anyString(), eq(Long.class), any(Object[].class))).thenReturn(40_000L);
        when(jdbc.queryForObject(anyString(), eq(Integer.class), any(Object[].class))).thenReturn(2);

        DaftarTagihanDto d = service.tagihan(jwt("21.0002", List.of("bendahara_pc"), List.of("infaq.read")),
                null, null, null, null, "TIDAK_WAJIB", 0, 20);

        assertThat(argumen.getFirst()).containsExactly("PC002");
        assertThat(d.ringkasan().anggota()).isEqualTo(2);
        assertThat(d.ringkasan().wajib()).isEqualTo(1);
        assertThat(d.ringkasan().diterimaBulanIni()).isEqualTo(40_000);
        assertThat(d.ringkasan().menungguVerifikasi()).isEqualTo(2);
        assertThat(d.total()).isEqualTo(1);
        assertThat(d.isi()).extracting(DaftarTagihanDto.Baris::npa).containsExactly("27.0002");
    }

    @Test
    void tagihanButuhIzinBaca() {
        assertThatThrownBy(() -> service.tagihan(jwt("21.0002", List.of("anggota"), List.of()), null, null, null, null, null, 0, 20))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void cakupanSqlTanpaKodeTidakMencakupApaPun() {
        List<Object> isi = new ArrayList<>();
        assertThat(InfaqService.cakupanSql(CakupanWilayah.builder().tingkat("PP").build(), isi)).isEmpty();
        assertThat(InfaqService.cakupanSql(CakupanWilayah.builder().tingkat("PD").build(), isi)).isEqualTo(" and a.pd = ?");
        assertThat(isi).containsExactly("\u0000");
    }
}

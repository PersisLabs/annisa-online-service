package id.or.persis.pemudi.annisaservice.service.dashboard;

import id.or.persis.pemudi.annisaservice.dto.dashboard.DashboardDto.Item;
import id.or.persis.pemudi.annisaservice.dto.dashboard.DashboardDto.Tahunan;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Cabang;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Daerah;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Wilayah;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.service.dashboard.DashboardService.Lingkup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.10
 */
@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    AnggotaRepository anggotaRepository;
    @InjectMocks
    DashboardService service;

    private static final Lingkup PC = new Lingkup("PC", "PW001", "PD001", "PC002", "PJ-1");

    private static Jwt jwt(List<String> roles, List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0101")
                .claim("roles", roles).claim("permissions", permissions).build();
    }

    @Test
    void tanpaIzinDashboardDitolak() {
        assertThatThrownBy(() -> service.ringkasan(jwt(List.of("admin_pc"), List.of("anggota.read_pc"))))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verifyNoInteractions(jdbc);
    }

    @Test
    void lingkupPpTanpaMembacaAnggota() {
        assertThat(service.lingkup(jwt(List.of("superadmin"), List.of())))
                .isEqualTo(new Lingkup("PP", null, null, null, null));
        verifyNoInteractions(anggotaRepository);
    }

    @Test
    void lingkupDariWilayahAnggotaLogin() {
        Anggota a = new Anggota();
        a.setNpa("21.0101");
        a.setPw(Wilayah.builder().kdPw("PW001").build());
        a.setPd(Daerah.builder().kdPd("PD001").build());
        a.setPc(Cabang.builder().kdPc("PC002").build());
        a.setPj(null);
        when(anggotaRepository.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.of(a));
        assertThat(service.lingkup(jwt(List.of("admin_pd"), List.of())))
                .isEqualTo(new Lingkup("PD", "PW001", "PD001", "PC002", DashboardService.KOSONG));
    }

    @Test
    void lingkupAnggotaTidakDikenalTidakMencocokkanApapun() {
        when(anggotaRepository.findByNpaAndDeletedAtIsNull("21.0101")).thenReturn(Optional.empty());
        Lingkup l = service.lingkup(jwt(List.of("admin_pw"), List.of()));
        assertThat(l.pw()).isEqualTo(DashboardService.KOSONG);
    }

    @Test
    void cakupanAnggotaPerTingkat() {
        List<Object> isi = new ArrayList<>();
        assertThat(DashboardService.cakupanAnggotaSql(new Lingkup("PP", null, null, null, null), isi)).isEmpty();
        assertThat(isi).isEmpty();

        assertThat(DashboardService.cakupanAnggotaSql(PC, isi)).isEqualTo(" and a.pc = ?");
        assertThat(isi).containsExactly("PC002");

        isi.clear();
        assertThat(DashboardService.cakupanAnggotaSql(new Lingkup("ANGGOTA", "PW001", "PD001", "PC002", "PJ-1"), isi))
                .isEqualTo(" and a.pc = ? and a.pj = ?");
        assertThat(isi).containsExactly("PC002", "PJ-1");

        isi.clear();
        DashboardService.cakupanAnggotaSql(new Lingkup("PW", "", null, null, null), isi);
        assertThat(isi).containsExactly(DashboardService.KOSONG);
    }

    @Test
    void cakupanStrukturMemakaiTingkatTersempit() {
        List<Object> isi = new ArrayList<>();
        assertThat(DashboardService.cakupanStrukturSql("PW", "kode_pj", PC, isi)).isEqualTo(" and kd_pw = ?");
        assertThat(DashboardService.cakupanStrukturSql("PD", "kode_pj", PC, isi)).isEqualTo(" and kd_pd = ?");
        assertThat(DashboardService.cakupanStrukturSql("PJ", "kode_pj", PC, isi)).isEqualTo(" and kd_pc = ?");
        assertThat(isi).containsExactly("PW001", "PD001", "PC002");

        isi.clear();
        Lingkup pj = new Lingkup("PJ", "PW001", "PD001", "PC002", "PJ-1");
        assertThat(DashboardService.cakupanStrukturSql("PJ", "kd_pj", pj, isi)).isEqualTo(" and kd_pj = ?");
        assertThat(DashboardService.cakupanStrukturSql("PC", "kd_pj", pj, isi)).isEqualTo(" and kd_pc = ?");
        assertThat(isi).containsExactly("PJ-1", "PC002");

        assertThat(DashboardService.cakupanStrukturSql("PJ", "kd_pj", new Lingkup("PP", null, null, null, null), isi))
                .isEmpty();
    }

    @Test
    void rentangUsia() {
        assertThat(DashboardService.rentangUsia("19")).isEqualTo("0–19");
        assertThat(DashboardService.rentangUsia("20")).isEqualTo("20–25");
        assertThat(DashboardService.rentangUsia("25")).isEqualTo("20–25");
        assertThat(DashboardService.rentangUsia("40")).isEqualTo("36–40");
        assertThat(DashboardService.rentangUsia("41")).isEqualTo("> 40");
        assertThat(DashboardService.rentangUsia("-1")).isNull();
        assertThat(DashboardService.rentangUsia("x")).isNull();
    }

    @Test
    void labelNilaiProduksi() {
        assertThat(DashboardService.labelDarah("AB+")).isEqualTo("AB");
        assertThat(DashboardService.labelDarah(" o ")).isEqualTo("O");
        assertThat(DashboardService.labelDarah("-")).isEqualTo("Tidak tahu");
        assertThat(DashboardService.labelMarital("single")).isEqualTo("Single");
        assertThat(DashboardService.labelMarital("-")).isNull();
        assertThat(DashboardService.labelJenis("KEHORMATAN")).isEqualTo("Kehormatan");
        assertThat(DashboardService.labelStatus("NON-ACTIVE")).isEqualTo("Non aktif");
        assertThat(DashboardService.labelStatus("NON ACTIVE")).isEqualTo("Non aktif");
        assertThat(DashboardService.labelStatus("MUTASI KE PERSISTRI")).isEqualTo("Mutasi");
        assertThat(DashboardService.labelPendidikan("KOSONG")).isNull();
        assertThat(DashboardService.labelPendidikan("S1")).isEqualTo("S1");
    }

    @Test
    void susunMenggabungkanNilaiTakDikenalSebagaiKosong() {
        Map<String, Long> mentah = new LinkedHashMap<>();
        mentah.put("MENIKAH", 5L);
        mentah.put("-", 2L);
        mentah.put("null", 1L);
        mentah.put("SINGLE", 3L);
        List<Item> hasil = DashboardService.susun(mentah, DashboardService::labelMarital,
                DashboardService.URUTAN_MARITAL, "Belum diisi");
        assertThat(hasil).containsExactly(
                new Item("Single", 3, false), new Item("Menikah", 5, false), new Item("Janda", 0, false),
                new Item("Duda", 0, false), new Item("Belum diisi", 3, true));
    }

    @Test
    void kumulatifMenghitungTahunSebelum2022() {
        Map<Integer, Long> perTahun = new HashMap<>();
        perTahun.put(2019, 10L);
        perTahun.put(null, 2L);
        perTahun.put(2023, 5L);
        perTahun.put(2026, 1L);
        List<Tahunan> hasil = DashboardService.kumulatif(perTahun, 2026);
        assertThat(hasil).extracting(Tahunan::tahun).containsExactly("2022", "2023", "2024", "2025", "2026");
        assertThat(hasil).extracting(Tahunan::total).containsExactly(12L, 17L, 17L, 17L, 18L);
        assertThat(hasil.get(1).baru()).isEqualTo(5);
    }

    @Test
    void tahunDariPrefixNpa() {
        assertThat(DashboardService.tahunNpa("22")).isEqualTo(2022);
        assertThat(DashboardService.tahunNpa("2.")).isNull();
        assertThat(DashboardService.tahunNpa(null)).isNull();
    }
}

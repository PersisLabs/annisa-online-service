package id.or.persis.pemudi.annisaservice.service.monografi;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.monografi.MonografiRequest;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.monografi.MonografiService.Unit;
import id.or.persis.pemudi.annisaservice.service.monografi.SkemaMonografi.Kolom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
 * Time: 04.41
 */
@ExtendWith(MockitoExtension.class)
class MonografiServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    CakupanAnggota cakupanAnggota;

    private final SkemaMonografi skema = new SkemaMonografi();
    private MonografiService service;

    private static final CakupanWilayah PC = CakupanWilayah.builder().tingkat("PC").pw("PW001").pd("PD001").pc("PC002").build();

    @BeforeEach
    void setUp() {
        service = new MonografiService(jdbc, cakupanAnggota, skema);
    }

    private static Jwt jwt(List<String> roles, List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0101")
                .claim("roles", roles).claim("permissions", permissions).build();
    }

    private static HttpStatus status(Throwable e) {
        return ((BusinessException) e).getHttpStatus();
    }

    private static String kode(Throwable e) {
        return ((BusinessException) e).getErrorCode();
    }

    @Test
    void skemaTiapTingkatSesuaiStrukturProduksi() {
        assertThat(skema.kolom(TingkatMonografi.PW)).hasSize(53);
        assertThat(skema.kolom(TingkatMonografi.PD)).hasSize(39);
        assertThat(skema.kolom(TingkatMonografi.PC)).hasSize(71);
        assertThat(skema.kolom(TingkatMonografi.PJ)).hasSize(27);
        assertThat(skema.kolom(TingkatMonografi.PJ)).extracting(Kolom::kolom).contains("no_telpon", "hari_ngantor", "tidak_herReg")
                .doesNotContain("no_kontak", "wkl_ketua");
        assertThat(skema.kolom(TingkatMonografi.PD)).extracting(Kolom::kolom).contains("penasihat", "bid_kominfo")
                .doesNotContain("wkl_bid_organisasi");
        // Kolom NOT NULL yang tidak wajib punya nilai pengganti.
        assertThat(skema.kolom(TingkatMonografi.PC)).filteredOn(k -> k.kolom().startsWith("bw_"))
                .allSatisfy(k -> assertThat(k.kosong()).isEqualTo(""));
        for (TingkatMonografi t : TingkatMonografi.values()) {
            assertThat(skema.kolom(t)).extracting(Kolom::bagian)
                    .allMatch(b -> skema.bagian().stream().anyMatch(x -> x.kode().equals(b)));
        }
    }

    @Test
    void tingkatDanIzin() {
        assertThatThrownBy(() -> TingkatMonografi.dari("pp")).satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.NOT_FOUND));
        assertThat(TingkatMonografi.dari(" PJ ")).isEqualTo(TingkatMonografi.PJ);
        assertThat(TingkatMonografi.PC.izin("delete")).isEqualTo("monografipc.delete");
        assertThat(TingkatMonografi.PJ.kolomRujukan()).isEqualTo("kd_monografi_pj");
    }

    @Test
    void daftarTanpaIzinDitolak() {
        assertThatThrownBy(() -> service.daftar(jwt(List.of("admin_pc"), List.of("monografipj.read")), TingkatMonografi.PC))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.FORBIDDEN));
        verifyNoInteractions(jdbc, cakupanAnggota);
    }

    @Test
    void periodeTanggalApaAdanya() {
        MonografiService.Periode p = MonografiService.periode("2025-02-17", "2027-02-17T00:00:00");
        assertThat(p.mulai()).isEqualTo(LocalDate.of(2025, 2, 17));
        assertThat(p.akhir()).isEqualTo(LocalDate.of(2027, 2, 17));
        assertThat(MonografiService.periode("2025-05-01", "2025-05-01").akhir()).isEqualTo(LocalDate.of(2025, 5, 1));
        assertThatThrownBy(() -> MonografiService.periode("2025-05-02", "2025-05-01"))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("PERIODE_TIDAK_VALID"));
        assertThatThrownBy(() -> MonografiService.periode(null, "2025-05-01"))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void cakupanMemakaiTingkatTersempit() {
        List<Object> isi = new ArrayList<>();
        assertThat(MonografiService.cakupanSql(TingkatMonografi.PW, PC, isi)).isEqualTo(" and m.kd_pw = ?");
        assertThat(isi).containsExactly("PW001");
        isi.clear();
        assertThat(MonografiService.cakupanSql(TingkatMonografi.PJ, PC, isi)).isEqualTo(" and m.kd_pc = ?");
        isi.clear();
        CakupanWilayah pj = CakupanWilayah.builder().tingkat("PJ").pc("PC002").pj("").build();
        assertThat(MonografiService.cakupanSql(TingkatMonografi.PJ, pj, isi)).isEqualTo(" and m.kd_pc = ? and m.kode_pj = ?");
        assertThat(isi).containsExactly("PC002", MonografiService.KOSONG);
        assertThat(MonografiService.cakupanSql(TingkatMonografi.PC, CakupanWilayah.builder().tingkat("PP").build(), isi)).isEmpty();

        assertThat(MonografiService.mencakup(TingkatMonografi.PJ, PC, new Unit("PW001", "PD001", "PC002", "J01", "X"))).isTrue();
        assertThat(MonografiService.mencakup(TingkatMonografi.PC, PC, new Unit("PW001", "PD001", "PC009", null, null))).isFalse();
    }

    @Test
    void unitPjDivalidasiSebelumKeDatabase() {
        assertThatThrownBy(() -> service.unit(TingkatMonografi.PJ, req("PJ00001", "Cijerah", "PC002", Map.of())))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("KODE_PJ_TIDAK_VALID"));
        assertThatThrownBy(() -> service.unit(TingkatMonografi.PJ, req("J01", " ", "PC002", Map.of())))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("NAMA_PJ_TIDAK_VALID"));
        assertThatThrownBy(() -> service.unit(TingkatMonografi.PC, req(" ", null, null, Map.of())))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("UNIT_WAJIB"));
        verifyNoInteractions(jdbc);
    }

    @Test
    void unitPdTanpaPwDitolak() {
        Map<String, Object> pd = new HashMap<>();
        pd.put("kd_pw", null);
        pd.put("nama_pd", "Garut");
        when(jdbc.queryForList(anyString(), eq("PD003"))).thenReturn(List.of(pd));
        assertThatThrownBy(() -> service.unit(TingkatMonografi.PD, req("PD003", null, null, Map.of())))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("PD_TANPA_INDUK"));
    }

    @Test
    void unitDiLuarCakupanDitolakSebelumMenyimpan() {
        when(jdbc.queryForList(anyString(), eq("PC009"))).thenReturn(List.of(Map.of("kd_pd", "PD009", "kd_pw", "PW002")));
        assertThatThrownBy(() -> service.siapkan(TingkatMonografi.PC, PC, req("PC009", null, null, Map.of()), null, Map.of()))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.FORBIDDEN));
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void galatIsianDikumpulkanDalamSatuPesan() {
        when(jdbc.queryForList(anyString(), eq("PC002"))).thenReturn(List.of(Map.of("kd_pd", "PD001", "kd_pw", "PW001")));
        when(jdbc.queryForObject(anyString(), eq(Integer.class), any(Object[].class))).thenAnswer(inv -> {
            String sql = inv.getArgument(0);
            return sql.contains("t_monografi_pc") ? 0 : 1; // wilayah valid, tidak bentrok
        });
        when(jdbc.queryForList(anyString(), eq(String.class))).thenReturn(List.of("SD", "SMP"));
        Map<String, Object> data = new HashMap<>();
        data.put("email", "bukan-email");
        data.put("hari", "Minggu");
        data.put("tingkat_pendidikan_mubalighah", List.of("SD", "PAUD"));
        assertThatThrownBy(() -> service.siapkan(TingkatMonografi.PC, PC, req("PC002", null, null, data), null, Map.of()))
                .satisfies(e -> {
                    assertThat(kode(e)).isEqualTo("DATA_TIDAK_VALID");
                    assertThat(e.getMessage()).contains("Email tidak valid", "Ketua wajib diisi", "Hari ngantor harus salah satu", "PAUD");
                });
    }

    @Test
    void isianLengkapDipisahPerTabel() {
        when(jdbc.queryForList(anyString(), eq("PC002"))).thenReturn(List.of(Map.of("kd_pd", "PD001", "kd_pw", "PW001")));
        when(jdbc.queryForObject(anyString(), eq(Integer.class), any(Object[].class))).thenAnswer(inv ->
                ((String) inv.getArgument(0)).contains("t_monografi_pc") ? 0 : 1);
        when(jdbc.queryForList(anyString(), eq(String.class))).thenReturn(List.of("SD", "SMP"));
        Map<String, Object> data = new HashMap<>(Map.of(
                "email", "pc.andir@contoh.id", "no_kontak", "0812 3456 789", "alamat_utama", "Jl. Contoh No. 1",
                "latitude", -6.9, "longitude", 107.6, "ketua", "Fulanah", "sekretaris", "Fulanah 2", "bendahara", "Fulanah 3",
                "hari", "Jumat", "pukul", "08:00"));
        data.put("musycab_terakhir_m", "2024-01-20");
        data.put("musycab_terakhir_h", "1445-07-08");
        data.put("tingkat_pendidikan_mubalighah", List.of("smp", "SD"));

        MonografiService.Isian i = service.siapkan(TingkatMonografi.PC, PC, req("PC002", null, null, data), null, Map.of());
        assertThat(i.induk()).containsEntry("kd_pw", "PW001").containsEntry("kd_pd", "PD001").containsEntry("kd_pc", "PC002")
                .containsEntry("provinsi", "32").containsKeys("kota", "kecamatan");
        assertThat(i.monografi()).containsEntry("email", "pc.andir@contoh.id").containsEntry("alamat_alternatif", "")
                .containsEntry("bw_utara", "").doesNotContainKey("ketua");
        assertThat(i.kejamiyyahan()).containsEntry("hari", "Jum'at").containsEntry("tingkat_pendidikan_mubalighah", "SMP,SD")
                .containsEntry("musycab_terakhir_h", "1445-07-08").doesNotContainKey("email");
    }

    private static MonografiRequest req(String kode, String namaPj, String pc, Map<String, Object> data) {
        return new MonografiRequest(kode, namaPj, pc, "32", "3273", "3273010", null, "2025-01-01", "2029-12-31", data);
    }
}

package id.or.persis.pemudi.annisaservice.service.performa;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.performa.PerformaRequest;
import id.or.persis.pemudi.annisaservice.dto.performa.SoalDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.performa.PerformaService.Unit;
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
 * Time: 03.45
 */
@ExtendWith(MockitoExtension.class)
class PerformaServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    CakupanAnggota cakupanAnggota;

    private final SoalPerforma soal = new SoalPerforma();
    private PerformaService service;

    private static final CakupanWilayah PC = CakupanWilayah.builder().tingkat("PC").pw("PW001").pd("PD001").pc("PC002").build();

    @BeforeEach
    void setUp() {
        service = new PerformaService(jdbc, cakupanAnggota, soal);
    }

    private static Jwt jwt(List<String> roles, List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0101")
                .claim("roles", roles).claim("permissions", permissions).build();
    }

    private static HttpStatus status(Throwable e) {
        return ((BusinessException) e).getHttpStatus();
    }

    private static PerformaRequest req(String kode, Map<String, String> jawaban) {
        return new PerformaRequest(kode, null, null, "Fulanah", null, null, "32", null, null, null,
                "2025-01", "2028-12", jawaban);
    }

    @Test
    void kunciFotoMengikutiPathLaravelPerTingkat() {
        Map<String, Object> r = new HashMap<>();
        r.put("foto", "PC59_18092025_173503.png");
        r.put("n_pw", "Jawa Barat");
        r.put("n_pd", "Kabupaten Bandung");
        r.put("n_pc", "Banjaran");
        r.put("nama_pj", "Ciapus");
        assertThat(PerformaService.kunciFoto(TingkatPerforma.PW, r)).isEqualTo("images/performa/pw/Jawa Barat/PC59_18092025_173503.png");
        assertThat(PerformaService.kunciFoto(TingkatPerforma.PC, r))
                .isEqualTo("images/performa/pc/Jawa Barat/Kabupaten Bandung/Banjaran/PC59_18092025_173503.png");
        assertThat(PerformaService.kunciFoto(TingkatPerforma.PJ, r))
                .isEqualTo("images/performa/pj/Jawa Barat/Kabupaten Bandung/Banjaran/Ciapus/PC59_18092025_173503.png");
        r.put("foto", "default.png");
        assertThat(PerformaService.kunciFoto(TingkatPerforma.PC, r)).isNull();
        r.put("foto", "../x.png");
        assertThat(PerformaService.kunciFoto(TingkatPerforma.PC, r)).isNull();
    }

    @Test
    void daftarTanpaIzinDitolak() {
        assertThatThrownBy(() -> service.daftar(jwt(List.of("admin_pc"), List.of("indexperformapj.read")), TingkatPerforma.PC))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.FORBIDDEN));
        verifyNoInteractions(jdbc, cakupanAnggota);
    }

    @Test
    void tingkatTakDikenal404() {
        assertThatThrownBy(() -> TingkatPerforma.dari("pp"))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.NOT_FOUND));
        assertThat(TingkatPerforma.dari(" PJ ")).isEqualTo(TingkatPerforma.PJ);
        assertThat(TingkatPerforma.PD.izin("update")).isEqualTo("indexperformapd.update");
    }

    @Test
    void kuesionerMemakaiTeksSesuaiTingkat() {
        SoalDto d = service.kuesioner(jwt(List.of("superadmin"), List.of()), TingkatPerforma.PC);
        assertThat(d.maksTotal()).isEqualTo(1080);
        assertThat(d.kategori()).hasSize(6);
        assertThat(d.kategori().get(2).soal()).anySatisfy(s -> {
            assertThat(s.kode()).isEqualTo("q4c");
            assertThat(s.teks()).contains("PC");
        });
        assertThat(d.isian()).hasSize(4);
    }

    @Test
    void periodeDibulatkanKeAwalDanAkhirBulan() {
        PerformaService.Periode p = PerformaService.periode("2025-02-17", "2027-02");
        assertThat(p.mulai()).isEqualTo(LocalDate.of(2025, 2, 1));
        assertThat(p.akhir()).isEqualTo(LocalDate.of(2027, 2, 28));
        assertThatThrownBy(() -> PerformaService.periode("2025-05", "2025-04"))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> PerformaService.periode("kemarin", "2025-04"))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void cakupanMemakaiTingkatTersempit() {
        List<Object> isi = new ArrayList<>();
        assertThat(PerformaService.cakupanSql(TingkatPerforma.PW, PC, isi)).isEqualTo(" and p.kd_pw = ?");
        assertThat(isi).containsExactly("PW001");
        isi.clear();
        assertThat(PerformaService.cakupanSql(TingkatPerforma.PJ, PC, isi)).isEqualTo(" and p.kd_pc = ?");
        assertThat(isi).containsExactly("PC002");
        isi.clear();
        assertThat(PerformaService.cakupanSql(TingkatPerforma.PJ, CakupanWilayah.builder().tingkat("PP").build(), isi)).isEmpty();
        isi.clear();
        CakupanWilayah pj = CakupanWilayah.builder().tingkat("PJ").pc("PC002").build();
        assertThat(PerformaService.cakupanSql(TingkatPerforma.PJ, pj, isi)).isEqualTo(" and p.kd_pc = ? and p.kd_pj = ?");
        assertThat(isi).containsExactly("PC002", PerformaService.KOSONG);
    }

    @Test
    void mencakupUnit() {
        assertThat(PerformaService.mencakup(TingkatPerforma.PJ, PC, new Unit("PW001", "PD001", "PC002", "J1", "x"))).isTrue();
        assertThat(PerformaService.mencakup(TingkatPerforma.PJ, PC, new Unit("PW001", "PD001", "PC009", "J1", "x"))).isFalse();
        assertThat(PerformaService.mencakup(TingkatPerforma.PD, PC, new Unit("PW001", "PD002", null, null, null))).isFalse();
        assertThat(PerformaService.mencakup(TingkatPerforma.PW, CakupanWilayah.builder().tingkat("PW").build(),
                new Unit("PW001", null, null, null, null))).isFalse();
    }

    @Test
    void jawabanBelumLengkapDitolak() {
        Map<String, String> j = SoalPerformaTest.jawabanMaks(soal);
        j.remove("q3d");
        j.put("q1a", " ");
        assertThatThrownBy(() -> service.jawaban(j, Map.of()))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.BAD_REQUEST))
                .hasMessageContaining("q1a").hasMessageContaining("q3d");
    }

    @Test
    void jawabanDiLuarPilihanDitolakKecualiNilaiLama() {
        Map<String, String> j = SoalPerformaTest.jawabanMaks(soal);
        j.put("q2a", "Jawaban lawas");
        assertThatThrownBy(() -> service.jawaban(j, Map.of()))
                .hasMessageContaining("q2a");
        assertThat(service.jawaban(j, Map.of("q2a", "Jawaban lawas"))).containsEntry("q2a", "Jawaban lawas");
    }

    @Test
    void soalDanIsianBersyaratDisimpanNullBilaTidakDitanyakan() {
        Map<String, String> j = new HashMap<>(SoalPerformaTest.jawabanMaks(soal));
        j.put("q4c", "Tidak Ada");
        j.put("q5c", "Aula masjid");
        j.put("q7c", "Ada");
        j.put("q8c", " Ustadzah Contoh ");
        j.put("q9c", "Ada");
        Map<String, String> h = service.jawaban(j, Map.of());
        assertThat(h).hasSize(71)
                .containsEntry("q5c", null).containsEntry("q6c", null)
                .containsEntry("q8c", "Ustadzah Contoh")
                .containsEntry("q9c", null).containsEntry("q10c", null);
    }

    @Test
    void tambahDiLuarCakupanDitolakSebelumMenulis() {
        when(cakupanAnggota.dari(any())).thenReturn(PC);
        when(jdbc.queryForList(anyString(), eq(String.class), eq("PD777"))).thenReturn(List.of("PW001"));
        Jwt j = jwt(List.of("admin_pc"), List.of("indexperformapd.create"));
        assertThatThrownBy(() -> service.tambah(j, TingkatPerforma.PD, req("PD777", SoalPerformaTest.jawabanMaks(soal))))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.FORBIDDEN));
        verify(jdbc, never()).update(any(org.springframework.jdbc.core.PreparedStatementCreator.class),
                any(org.springframework.jdbc.support.KeyHolder.class));
    }

    @Test
    void pjWajibNamaDanPcInduk() {
        PerformaRequest r = new PerformaRequest("J-01", " ", "PC002", "Fulanah", null, null, "32", "3273", "3273010",
                "3273010001", "2025-01", "2028-12", Map.of());
        assertThatThrownBy(() -> service.unit(TingkatPerforma.PJ, r))
                .satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.BAD_REQUEST))
                .hasMessageContaining("Nama PJ");
    }

    @Test
    void wilayahWajibBerjenjang() {
        PerformaRequest r = new PerformaRequest("PC002", null, null, "Fulanah", null, null, "32", "", null, null,
                "2025-01", "2028-12", Map.of());
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq("32"))).thenReturn(1);
        assertThatThrownBy(() -> service.wilayah(TingkatPerforma.PC, r))
                .hasMessageContaining("Kota/kabupaten wajib diisi");
    }

    @Test
    void hitungUlangHanyaSuperadmin() {
        assertThatThrownBy(() -> service.hitungUlang(jwt(List.of("admin_pw"), List.of("indexperformapw.update")), TingkatPerforma.PW))
                .isInstanceOf(BusinessException.class).satisfies(e -> assertThat(status(e)).isEqualTo(HttpStatus.FORBIDDEN));
        verifyNoInteractions(jdbc);
    }

    @Test
    void hitungUlangMemperbaruiHanyaPoinYangBerubah() {
        Map<String, String> jawaban = new HashMap<>();
        soal.soal().forEach(x -> jawaban.put(x.kode(), x.pilihan().stream().max((a, b) -> Integer.compare(a.poin(), b.poin())).orElseThrow().label()));
        Map<String, Integer> poin = soal.hitung(jawaban);
        int total = poin.values().stream().mapToInt(Integer::intValue).sum();

        Map<String, Object> sesuai = new HashMap<>(jawaban);
        sesuai.put("kd", 1L);
        sesuai.put("total_point", total);
        poin.forEach((k, v) -> sesuai.put("point_" + k, v));
        Map<String, Object> usang = new HashMap<>(sesuai);
        usang.put("kd", 2L);
        usang.put("total_point", 3);

        when(jdbc.queryForList(anyString())).thenReturn(List.of(sesuai, usang));
        PerformaService.HasilHitungUlang h = service.hitungUlang(jwt(List.of("superadmin"), List.of()), TingkatPerforma.PD);

        assertThat(h.tingkat()).isEqualTo("pd");
        assertThat(h.diperiksa()).isEqualTo(2);
        assertThat(h.diperbarui()).isEqualTo(1);
        verify(jdbc).update(org.mockito.ArgumentMatchers.startsWith("update t_performa_pd set total_point = ?"), any(Object[].class));
    }
}

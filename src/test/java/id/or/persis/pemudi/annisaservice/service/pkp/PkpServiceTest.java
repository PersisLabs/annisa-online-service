package id.or.persis.pemudi.annisaservice.service.pkp;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.caang.ApprovalHasilDto;
import id.or.persis.pemudi.annisaservice.dto.pkp.PkpDto;
import id.or.persis.pemudi.annisaservice.dto.pkp.PkpRequest;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.esyahadah.EsyahadahService;
import id.or.persis.pemudi.annisaservice.service.esyahadah.JenisSyahadah;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 04.14
 */
@ExtendWith(MockitoExtension.class)
class PkpServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    CakupanAnggota cakupanAnggota;
    @Mock
    StorageService storage;
    @Mock
    EsyahadahService esyahadahService;

    private PkpService service;

    private static final CakupanWilayah PP = CakupanWilayah.builder().tingkat("PP").build();
    private static final CakupanWilayah PD = CakupanWilayah.builder().tingkat("PD").pw("PW001").pd("PD001").build();
    private static final CakupanWilayah ANGGOTA = CakupanWilayah.builder().tingkat("ANGGOTA").pc("PC002").pj("PJ01").build();

    @BeforeEach
    void setUp() {
        service = new PkpService(jdbc, cakupanAnggota, storage, esyahadahService);
    }

    private static Jwt jwt(String... permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0101")
                .claim("roles", List.of("admin_pd")).claim("permissions", List.of(permissions)).build();
    }

    private static Map<String, Object> peserta(long id, String status) {
        Map<String, Object> r = new HashMap<>();
        r.put("id", id);
        r.put("status", status);
        r.put("npa", "21.0101");
        r.put("nama_lengkap", "Fulanah Uji");
        return r;
    }

    @Test
    void kelulusanMengikutiAturanNilai() {
        assertThat(PkpService.kelulusan(List.of("A", "B", "C"))).isEqualTo("LULUS");
        assertThat(PkpService.kelulusan(List.of("C", "C", "C", "C"))).isEqualTo("LULUS");
        assertThat(PkpService.kelulusan(List.of("A", "A", "D"))).isEqualTo("TIDAK_LULUS");
        assertThat(PkpService.kelulusan(Arrays.asList("A", null, "B"))).isEqualTo("BELUM");
        assertThat(PkpService.kelulusan(List.of())).isEqualTo("BELUM");
    }

    @Test
    void sqlMemakaiKolomNilaiYangBerlaku() {
        String pkp = PkpService.sqlPilih(JenisPkp.PKP1);
        assertThat(pkp).contains("from t_pkp1 p").contains("p.manajemen_organisasi").contains("null tanggal_selesai")
                .doesNotContain("dasar_manajemen");
        String tam = PkpService.sqlPilih(JenisPkp.PKP2);
        assertThat(tam).contains("from t_pkp2 p").contains("p.eksplorasi_minat_bakat").contains("p.tanggal_pkp_end");
        assertThat(pkp).contains("c.foto");
    }

    @Test
    void dtoMenyertakanFotoAnggota() {
        Map<String, Object> r = peserta(8, "INIT");
        r.put("foto", "FULANAH_01012026_101010.jpg");
        assertThat(PkpService.dto(JenisPkp.PKP1, r, List.of()).foto()).isEqualTo("FULANAH_01012026_101010.jpg");
    }

    @Test
    void dtoMemetakanNilaiCamelCaseDanKelulusan() {
        Map<String, Object> r = peserta(7, "INIT");
        r.put("kepemimpinan", "A");
        r.put("manajemen_organisasi", "B");
        r.put("teknik_menyelesaikan_masalah", "C");
        r.put("tanggal", "2026-12-05 00:00:00");
        PkpDto d = PkpService.dto(JenisPkp.PKP1, r, List.of());
        assertThat(d.nilai()).containsEntry("manajemenOrganisasi", "B").containsEntry("teknikMasalah", "C");
        assertThat(d.kelulusan()).isEqualTo("LULUS");
        assertThat(d.tanggal()).isEqualTo("2026-12-05");
        assertThat(d.berkas()).isNull();
    }

    @Test
    void validasiUbahMenolakNilaiDanTanggalSalah() {
        assertThatThrownBy(() -> service.siapkan(JenisPkp.PKP2,
                new PkpRequest(" ", "2026-12-06", "2026-12-05", Map.of("diskusi", "E", "kepemimpinan", "A"))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Lokasi wajib diisi")
                .hasMessageContaining("Tanggal selesai tidak boleh")
                .hasMessageContaining("diskusi harus A, B, C, atau D")
                .hasMessageContaining("kepemimpinan tidak dikenal");
    }

    @Test
    void ubahNilaiKosongMenjadiNull() {
        Map<String, Object> k = service.siapkan(JenisPkp.PKP1, new PkpRequest(null, null, null,
                new HashMap<>(Map.of("kepemimpinan", "b", "teknikMasalah", ""))));
        assertThat(k).containsEntry("kepemimpinan", "B").containsEntry("teknik_menyelesaikan_masalah", null)
                .doesNotContainKey("lokasi");
    }

    @Test
    void tanggalDisimpanSebagaiTeksTanpaGeserZonaWaktu() {
        Map<String, Object> k = service.siapkan(JenisPkp.PKP2, new PkpRequest(null, "2026-12-05", "2026-12-08T00:00:00", null));
        assertThat(k).containsEntry("tanggal_pkp", "2026-12-05").containsEntry("tanggal_pkp_end", "2026-12-08");
    }

    @Test
    void approvalPdMelewatiYangSudahLebihTinggi() {
        when(cakupanAnggota.dari(any())).thenReturn(PD);
        when(jdbc.queryForList(contains("from t_pkp2 p"), eq("PD001"), eq("PD001"), eq(1L))).thenReturn(List.of(peserta(1, "INIT")));
        when(jdbc.queryForList(contains("from t_pkp2 p"), eq("PD001"), eq("PD001"), eq(2L))).thenReturn(List.of(peserta(2, "APPROVED_BY_PW")));
        when(jdbc.queryForList(contains("from t_pkp2 p"), eq("PD001"), eq("PD001"), eq(3L))).thenReturn(List.of());

        ApprovalHasilDto h = service.setujui(jwt("pkp2.approve"), JenisPkp.PKP2, List.of(1L, 2L, 3L));

        assertThat(h.status()).isEqualTo("APPROVED_BY_PD");
        assertThat(h.disetujui()).containsExactly(1L);
        assertThat(h.dilewati()).extracting(ApprovalHasilDto.Dilewati::id).containsExactly(2L, 3L);
        verify(jdbc).update(contains("update t_pkp2 set status = ?"), eq("APPROVED_BY_PD"), any(), eq(1L));
    }

    @Test
    void approvalPpPkpDenganNilaiLengkapMenerbitkanEsyahadahSekali() {
        when(cakupanAnggota.dari(any())).thenReturn(PP);
        Map<String, Object> lengkap = peserta(1, "APPROVED_BY_PW");
        lengkap.putAll(Map.of("kepemimpinan", "A", "manajemen_organisasi", "B", "teknik_menyelesaikan_masalah", "D"));
        Map<String, Object> kurang = peserta(2, "INIT");
        kurang.put("kepemimpinan", "A");
        Map<String, Object> sudah = peserta(3, "APPROVED_BY_PD");
        sudah.putAll(Map.of("kepemimpinan", "A", "manajemen_organisasi", "A", "teknik_menyelesaikan_masalah", "A"));
        when(jdbc.queryForList(contains("from t_pkp1 p"), eq(1L))).thenReturn(List.of(lengkap));
        when(jdbc.queryForList(contains("from t_pkp1 p"), eq(2L))).thenReturn(List.of(kurang));
        when(jdbc.queryForList(contains("from t_pkp1 p"), eq(3L))).thenReturn(List.of(sudah));
        when(esyahadahService.sudahTerbit(JenisSyahadah.PKP1, "1")).thenReturn(false);
        when(esyahadahService.sudahTerbit(JenisSyahadah.PKP1, "3")).thenReturn(true);
        when(esyahadahService.terbitkan(JenisSyahadah.PKP1, "1", null, null)).thenReturn(50L);

        ApprovalHasilDto h = service.setujui(jwt("pkp1.approve"), JenisPkp.PKP1, List.of(1L, 2L, 3L));

        assertThat(h.disetujui()).containsExactly(1L, 2L, 3L);
        // Nilai D (tidak lulus) tetap terbit dan dikirim; nilai belum lengkap & sudah terbit tidak.
        verify(esyahadahService).kirimSetelahCommit(JenisSyahadah.PKP1, 50L, true);
        verify(esyahadahService, never()).terbitkan(eq(JenisSyahadah.PKP1), eq("2"), any(), any());
        verify(esyahadahService, never()).terbitkan(eq(JenisSyahadah.PKP1), eq("3"), any(), any());
    }

    @Test
    void approvalPpTamDenganNilaiLengkapMenerbitkanEsyahadahTam() {
        when(cakupanAnggota.dari(any())).thenReturn(PP);
        Map<String, Object> lengkap = peserta(1, "APPROVED_BY_PW");
        lengkap.putAll(Map.of("team_building", "A", "trainer_skill", "B", "eksplorasi_minat_bakat", "B", "diskusi", "C"));
        when(jdbc.queryForList(contains("from t_pkp2 p"), eq(1L))).thenReturn(List.of(lengkap));
        when(jdbc.queryForList(contains("from t_pkp2 p"), eq(2L))).thenReturn(List.of(peserta(2, "INIT")));
        when(esyahadahService.sudahTerbit(JenisSyahadah.TAM, "1")).thenReturn(false);
        when(esyahadahService.terbitkan(JenisSyahadah.TAM, "1", null, null)).thenReturn(70L);

        service.setujui(jwt("pkp2.approve"), JenisPkp.PKP2, List.of(1L, 2L));

        verify(esyahadahService).kirimSetelahCommit(JenisSyahadah.TAM, 70L, true);
        // Nilai belum lengkap: belum terbit.
        verify(esyahadahService, never()).terbitkan(eq(JenisSyahadah.TAM), eq("2"), any(), any());
    }

    @Test
    void approvalButuhIzinApproveDanTingkatPimpinan() {
        assertThatThrownBy(() -> service.setujui(jwt("pkp1.update"), JenisPkp.PKP1, List.of(1L)))
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        when(cakupanAnggota.dari(any())).thenReturn(ANGGOTA);
        assertThatThrownBy(() -> service.setujui(jwt("pkp1.approve"), JenisPkp.PKP1, List.of(1L)))
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode()).isEqualTo("TINGKAT_TIDAK_BERWENANG"));
        verify(jdbc, never()).update(contains("update t_pkp1"), any(Object[].class));
    }

    @Test
    void unduhBerkasTamMemakaiFolderLamaDanGalatPenyimpanan() {
        when(cakupanAnggota.dari(any())).thenReturn(PP);
        when(jdbc.queryForList(contains("from t_pkp2 p"), eq(4L))).thenReturn(List.of(peserta(4, "INIT")));
        when(jdbc.queryForList(contains("from t_pkp2_file"), eq(9L), eq(4L))).thenReturn(List.of(Map.of("path", "bukti_1.png")));
        when(storage.downloadFile("tam_file/bukti_1.png")).thenThrow(S3Exception.builder().statusCode(403).message("ditolak").build());

        assertThatThrownBy(() -> service.unduh(jwt("pkp2.read"), JenisPkp.PKP2, 4L, 9L))
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode()).isEqualTo("PENYIMPANAN_TIDAK_TERSEDIA"));
    }

    @Test
    void jenisBerkasDariTipeFile() {
        assertThat(PkpService.berkasDto(Map.of("id", 1L, "path", "a.pdf", "filetype", "pdf")).jenis()).isEqualTo("SURAT_REKOMENDASI");
        assertThat(PkpService.berkasDto(Map.of("id", 2L, "path", "a.png", "filetype", "png")).jenis()).isEqualTo("BUKTI_TRANSFER");
    }
}

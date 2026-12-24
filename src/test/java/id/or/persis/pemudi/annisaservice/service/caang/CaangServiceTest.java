package id.or.persis.pemudi.annisaservice.service.caang;

import id.or.persis.pemudi.annisaservice.config.WhatsAppConfig;
import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.caang.ApprovalHasilDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.esyahadah.EsyahadahService;
import id.or.persis.pemudi.annisaservice.service.esyahadah.JenisSyahadah;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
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
 * Time: 05.00
 */
@ExtendWith(MockitoExtension.class)
class CaangServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    CakupanAnggota cakupanAnggota;
    @Mock
    WhatsAppService whatsAppService;
    @Mock
    WhatsAppConfig whatsAppConfig;
    @Mock
    MailService mailService;
    @Mock
    EsyahadahService esyahadahService;
    @Mock
    StorageService storage;

    private CaangService service;

    private static final CakupanWilayah PP = CakupanWilayah.builder().tingkat("PP").build();
    private static final CakupanWilayah PD = CakupanWilayah.builder().tingkat("PD").pw("PW001").pd("PD001").build();
    private static final CakupanWilayah PC = CakupanWilayah.builder().tingkat("PC").pw("PW001").pd("PD001").pc("PC002").build();
    private static final CakupanWilayah ANGGOTA = CakupanWilayah.builder().tingkat("ANGGOTA").pc("PC002").pj("PJ01").build();

    @BeforeEach
    void setUp() {
        service = new CaangService(jdbc, cakupanAnggota, whatsAppService, whatsAppConfig, mailService, esyahadahService, storage);
    }

    private static Jwt jwt(List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0101")
                .claim("roles", List.of("admin_pc")).claim("permissions", permissions).build();
    }

    private static String kode(Throwable e) {
        return ((BusinessException) e).getErrorCode();
    }

    private static Map<String, Object> caang(long id, String status) {
        Map<String, Object> r = new HashMap<>();
        r.put("id_caang", id);
        r.put("status", status);
        r.put("nama_lengkap", "Fulanah Uji");
        r.put("no_telpon", "081200000000");
        return r;
    }

    @Test
    void kunciFotoMengikutiFolderJenisDanMengabaikanFotoBawaan() {
        when(cakupanAnggota.dari(any())).thenReturn(PP);
        Map<String, Object> asli = caang(7, "INIT");
        asli.put("foto", "CAANG_FULANAH_01012026.jpg");
        Map<String, Object> bawaan = caang(8, "INIT");
        bawaan.put("foto", "default.png");
        Map<String, Object> aneh = caang(9, "INIT");
        aneh.put("foto", "../rahasia.png");
        when(jdbc.queryForList(anyString(), eq(7L))).thenReturn(List.of(asli));
        when(jdbc.queryForList(anyString(), eq(8L))).thenReturn(List.of(bawaan));
        when(jdbc.queryForList(anyString(), eq(9L))).thenReturn(List.of(aneh));
        Jwt j = jwt(List.of("caang.read", "muhadloroh.read"));

        assertThat(service.kunciFoto(j, JenisCalon.CAANG, 7L)).isEqualTo("images/caang/CAANG_FULANAH_01012026.jpg");
        assertThat(service.kunciFoto(j, JenisCalon.MUHADLOROH, 7L)).isEqualTo("images/muhadoroh/CAANG_FULANAH_01012026.jpg");
        assertThat(service.kunciFoto(j, JenisCalon.CAANG, 8L)).isNull();
        assertThat(service.kunciFoto(j, JenisCalon.CAANG, 9L)).isNull();
        assertThatThrownBy(() -> service.kunciFoto(jwt(List.of()), JenisCalon.CAANG, 7L)).isInstanceOf(BusinessException.class);
    }

    @Test
    void fotoCaangDisalinKeFolderAnggotaDenganCadanganPraMaruf() {
        when(storage.downloadFile("images/caang/CAANG_A.jpg")).thenReturn(new byte[]{1});
        service.salinFotoKeAnggota("CAANG_A.jpg");
        verify(storage).simpan("images/anggota/CAANG_A.jpg", new byte[]{1}, "image/jpeg");

        when(storage.downloadFile("images/caang/MUH_B.png")).thenThrow(NoSuchKeyException.builder().message("x").build());
        when(storage.downloadFile("images/muhadoroh/MUH_B.png")).thenReturn(new byte[]{2});
        service.salinFotoKeAnggota("MUH_B.png");
        verify(storage).simpan("images/anggota/MUH_B.png", new byte[]{2}, "image/png");

        service.salinFotoKeAnggota("default.png");
        service.salinFotoKeAnggota(null);
        verify(storage, never()).downloadFile("images/caang/default.png");
    }

    @Test
    void cakupanSqlMengikutiTingkatPengguna() {
        List<Object> isi = new ArrayList<>();
        assertThat(CaangService.cakupanSql(PP, isi)).isEmpty();
        assertThat(isi).isEmpty();

        assertThat(CaangService.cakupanSql(PD, isi)).contains("c.pd = ?").contains("p.kd_pd = ?");
        assertThat(isi).containsExactly("PD001", "PD001");

        isi.clear();
        assertThat(CaangService.cakupanSql(PC, isi)).isEqualTo(" and c.pc = ?");
        assertThat(isi).containsExactly("PC002");

        isi.clear();
        CakupanWilayah pwTanpaKode = CakupanWilayah.builder().tingkat("PW").build();
        CaangService.cakupanSql(pwTanpaKode, isi);
        assertThat(isi).containsOnly(CaangService.KOSONG);
    }

    @Test
    void statusMeritalJandaDisimpanSebagaiDudaSepertiProduksi() {
        List<String> galat = new ArrayList<>();
        assertThat(CaangService.meritalKeDb(JenisCalon.CAANG, "janda", galat)).isEqualTo("DUDA");
        assertThat(CaangService.meritalKeDb(JenisCalon.MUHADLOROH, "janda", galat)).isEqualTo("JANDA");
        assertThat(CaangService.meritalKeDb(JenisCalon.CAANG, "SINGLE", galat)).isEqualTo("SINGLE");
        assertThat(galat).isEmpty();
        assertThat(CaangService.meritalKeDb(JenisCalon.CAANG, "CERAI", galat)).isNull();
        assertThat(galat).hasSize(1);
        assertThat(CaangService.meritalDariDb("DUDA")).isEqualTo("JANDA");
        assertThat(CaangService.meritalDariDb("")).isNull();
    }

    @Test
    void sqlMuhadlorohMemakaiTabelDanKolomIdnyaTanpaKelulusan() {
        String sql = CaangService.sqlPilih(JenisCalon.MUHADLOROH);
        assertThat(sql).contains("from t_muhadloroh c").contains("c.id_muhadloroh id_caang").contains("null status_kelulusan");
        assertThat(CaangService.sqlPilih(JenisCalon.CAANG)).contains("from t_caang c").contains("c.status_kelulusan status_kelulusan");
    }

    @Test
    void approvalPpMuhadlorohTidakMengirimWhatsAppDanMemakaiIzinMuhadloroh() {
        assertThatThrownBy(() -> service.setujui(jwt(List.of("caang.update")), JenisCalon.MUHADLOROH, List.of(5L)))
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        when(cakupanAnggota.dari(any())).thenReturn(PP);
        Map<String, Object> m = caang(5, "INIT");
        m.put("tempat_maruf", "Aula Contoh");
        m.put("maruf_mulai", "2026-12-06 00:00:00");
        when(jdbc.queryForList(contains("from t_muhadloroh c"), eq(5L))).thenReturn(List.of(m));
        when(esyahadahService.terbitkan(JenisSyahadah.PRAMARUF, "5", "Aula Contoh", java.time.LocalDate.of(2026, 12, 6))).thenReturn(77L);

        ApprovalHasilDto h = service.setujui(jwt(List.of("muhadloroh.update")), JenisCalon.MUHADLOROH, List.of(5L));

        assertThat(h.disetujui()).containsExactly(5L);
        verify(jdbc).update(contains("update t_muhadloroh set status = ?"), eq("APPROVED_BY_PP"), any(), eq(5L));
        // Notifikasi muhadloroh dikirim bersama e-Syahadah pra ma'ruf, bukan pesan approval caang.
        verify(esyahadahService).kirimSetelahCommit(JenisSyahadah.PRAMARUF, 77L, true);
        verifyNoInteractions(whatsAppService);
    }

    @Test
    void masaAktifKtaMengikutiAturanLama() {
        assertThat(CaangService.masaAktif(LocalDate.of(2000, 5, 1))).isEqualTo(LocalDate.of(2026, 12, 30));
        assertThat(CaangService.masaAktif(LocalDate.of(1987, 1, 1))).isEqualTo(LocalDate.of(2026, 12, 30));
        assertThat(CaangService.masaAktif(LocalDate.of(1980, 3, 9))).isEqualTo(LocalDate.of(2021, 3, 9));
    }

    @Test
    void approvalOlehPdHanyaMenaikkanStatusDanMelewatiYangSudahLebihTinggi() {
        when(cakupanAnggota.dari(any())).thenReturn(PD);
        when(jdbc.queryForList(anyString(), eq("PD001"), eq("PD001"), eq(1L))).thenReturn(List.of(caang(1, "APPROVED_BY_PC")));
        when(jdbc.queryForList(anyString(), eq("PD001"), eq("PD001"), eq(2L))).thenReturn(List.of(caang(2, "APPROVED_BY_PW")));
        when(jdbc.queryForList(anyString(), eq("PD001"), eq("PD001"), eq(3L))).thenReturn(List.of());

        ApprovalHasilDto h = service.setujui(jwt(List.of("caang.update")), JenisCalon.CAANG, List.of(1L, 2L, 3L, 1L));

        assertThat(h.status()).isEqualTo("APPROVED_BY_PD");
        assertThat(h.disetujui()).containsExactly(1L);
        assertThat(h.dilewati()).extracting(ApprovalHasilDto.Dilewati::id).containsExactly(2L, 3L);
        verify(jdbc).update(contains("pd = ?"), eq("APPROVED_BY_PD"), eq("PD001"), any(), eq(1L));
        verifyNoInteractions(whatsAppService);
    }

    @Test
    void approvalOlehPpMemberiTahuCaangLewatWhatsApp() {
        when(cakupanAnggota.dari(any())).thenReturn(PP);
        when(jdbc.queryForList(anyString(), eq(5L))).thenReturn(List.of(caang(5, "APPROVED_BY_PW")));

        ApprovalHasilDto h = service.setujui(jwt(List.of("caang.update")), JenisCalon.CAANG, List.of(5L));

        assertThat(h.disetujui()).containsExactly(5L);
        verify(whatsAppService).sendWelcomeNotification(eq("081200000000"), contains("APPROVED"));
    }

    @Test
    void approvalDitolakUntukAnggotaBiasaDanTanpaIzin() {
        assertThatThrownBy(() -> service.setujui(jwt(List.of("caang.read")), JenisCalon.CAANG, List.of(1L)))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        when(cakupanAnggota.dari(any())).thenReturn(ANGGOTA);
        assertThatThrownBy(() -> service.setujui(jwt(List.of("caang.update")), JenisCalon.CAANG, List.of(1L)))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("TINGKAT_TIDAK_BERWENANG"));
        assertThatThrownBy(() -> service.setujui(jwt(List.of("caang.update")), JenisCalon.CAANG, List.of()))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("ID_KOSONG"));
    }

    @Test
    void kelulusanHanyaSetelahDisetujuiPpDanStatusValid() {
        Jwt j = jwt(List.of("anggota.update_pc"));
        assertThatThrownBy(() -> service.tetapkanKelulusan(j, 1L, "MUNGKIN"))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("KELULUSAN_TIDAK_VALID"));

        when(cakupanAnggota.dari(any())).thenReturn(PC);
        when(jdbc.queryForList(anyString(), eq("PC002"), eq(1L))).thenReturn(List.of(caang(1, "APPROVED_BY_PW")));
        assertThatThrownBy(() -> service.tetapkanKelulusan(j, 1L, "LULUS"))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("BELUM_DISETUJUI_PP"));
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void tidakLulusHanyaMengubahStatusDanMemberiTahu() {
        when(cakupanAnggota.dari(any())).thenReturn(PC);
        when(jdbc.queryForList(anyString(), eq("PC002"), eq(1L))).thenReturn(List.of(caang(1, "APPROVED_BY_PP")));

        var h = service.tetapkanKelulusan(jwt(List.of("anggota.update_pc")), 1L, "tidak_lulus");

        assertThat(h.kelulusan()).isEqualTo("TIDAK_LULUS");
        assertThat(h.npa()).isNull();
        verify(jdbc).update(contains("TIDAK_LULUS"), any(), eq(1L));
        verify(whatsAppService).sendWelcomeNotification(eq("081200000000"), contains("TIDAK LULUS"));
    }

    @Test
    void lulusDitolakBilaDataTidakMuatDiTabelAnggota() {
        Map<String, Object> r = caang(1, "APPROVED_BY_PP");
        r.put("nama_lengkap", "N".repeat(60));
        r.put("tempat_lahir", "Bandung");
        r.put("pekerjaan", "Pegawai Badan Usaha Milik Negara");
        r.put("email", "uji@contoh.id");
        r.put("alamat", "Jl. Contoh");
        r.put("status_merital", null);
        r.put("tanggal_lahir", "0000-00-00");
        r.put("pc", "PC002");
        assertThatThrownBy(() -> CaangService.cekSiapJadiAnggota(r))
                .satisfies(e -> {
                    assertThat(kode(e)).isEqualTo("DATA_BELUM_LENGKAP");
                    assertThat(e.getMessage()).contains("Nama maksimal 50", "Pekerjaan maksimal 25",
                            "Status merital", "Tanggal lahir");
                });
    }

    @Test
    void npaBerikutnyaResetTiapTahunDanMelewatiNpaTerpakai() {
        String yy = String.format("%02d", Year.now().getValue() % 100);
        when(jdbc.queryForList(contains("t_temp_last_npa")))
                .thenReturn(List.of(Map.of("id", 1, "year", "2020", "counter", 57)));
        when(jdbc.queryForObject(anyString(), eq(Integer.class), any(Object[].class))).thenAnswer(inv ->
                (yy + ".0001").equals(inv.getArgument(2)) ? 1 : 0);

        assertThat(service.npaBerikutnya()).isEqualTo(yy + ".0002");
        verify(jdbc).update(contains("update t_temp_last_npa"), eq(yy + ".0002"), eq(String.valueOf(Year.now().getValue())),
                eq(yy), eq("0002"), eq(2), eq(1L));
    }

    private static byte[] png() throws java.io.IOException {
        var img = new java.awt.image.BufferedImage(400, 300, java.awt.image.BufferedImage.TYPE_INT_RGB);
        var out = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    @Test
    void gantiFotoMenyimpanKeFolderJenisDanMenghapusFotoLama() throws Exception {
        when(cakupanAnggota.dari(any())).thenReturn(PP);
        Map<String, Object> r = caang(7, "INIT");
        r.put("nama_lengkap", "Fulanah Uji");
        r.put("foto", "MUHADLOROH_LAMA.JPG");
        when(jdbc.queryForList(anyString(), eq(7L))).thenReturn(List.of(r));
        var file = new org.springframework.mock.web.MockMultipartFile("file", "f.png", "image/png", png());

        service.gantiFoto(jwt(List.of("muhadloroh.update")), JenisCalon.MUHADLOROH, 7L, file);

        org.mockito.Mockito.verify(storage).simpan(org.mockito.ArgumentMatchers.startsWith("images/muhadoroh/MUHADLOROH_FULANAH_UJI_"),
                any(), eq("image/jpeg"));
        org.mockito.Mockito.verify(storage).deleteFile("images/muhadoroh/MUHADLOROH_LAMA.JPG");
    }

    @Test
    void gantiFotoTanpaIzinAtauBukanGambarDitolak() {
        var bukan = new org.springframework.mock.web.MockMultipartFile("file", "f.png", "image/png", "teks".getBytes());
        assertThatThrownBy(() -> service.gantiFoto(jwt(List.of("caang.read")), JenisCalon.CAANG, 7L, bukan))
                .isInstanceOf(BusinessException.class);
        when(cakupanAnggota.dari(any())).thenReturn(PP);
        when(jdbc.queryForList(anyString(), eq(7L))).thenReturn(List.of(caang(7, "INIT")));
        assertThatThrownBy(() -> service.gantiFoto(jwt(List.of("caang.update")), JenisCalon.CAANG, 7L, bukan))
                .hasMessageContaining("JPG atau PNG");
        org.mockito.Mockito.verifyNoInteractions(storage);
    }

    @Test
    void namaFotoCalon() {
        assertThat(CaangService.namaFoto(JenisCalon.CAANG, "Siti 'Aisyah", java.time.LocalDateTime.of(2026, 12, 25, 6, 16)))
                .isEqualTo("CAANG_SITI_AISYAH_25122026_061600.JPG");
    }
}

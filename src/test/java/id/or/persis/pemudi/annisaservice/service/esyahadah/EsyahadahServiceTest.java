package id.or.persis.pemudi.annisaservice.service.esyahadah;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.esyahadah.CsvMarufHasilDto;
import id.or.persis.pemudi.annisaservice.dto.esyahadah.TerbitRequest;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.CakupanAnggota;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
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

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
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
 * Date: 24/12/26
 * Time: 04.44
 */
@ExtendWith(MockitoExtension.class)
class EsyahadahServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    CakupanAnggota cakupanAnggota;
    @Mock
    EsyahadahPdf pdf;
    @Mock
    StorageService storage;
    @Mock
    MailService mailService;
    @Mock
    WhatsAppService whatsAppService;

    private EsyahadahService service;

    private static final CakupanWilayah PP = CakupanWilayah.builder().tingkat("PP").build();
    private static final CakupanWilayah PD = CakupanWilayah.builder().tingkat("PD").pw("PW001").pd("PD001").build();

    @BeforeEach
    void setUp() {
        service = new EsyahadahService(jdbc, cakupanAnggota, pdf, storage, mailService, whatsAppService);
    }

    private static Jwt jwt(String npa, String... permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject(npa)
                .claim("roles", List.of("admin_pp")).claim("permissions", List.of(permissions)).build();
    }

    private static Map<String, Object> syahadah(long id, String npa) {
        Map<String, Object> r = new HashMap<>();
        r.put("id", id);
        r.put("ref", "A1");
        r.put("no_urut", "81");
        r.put("bulan", 12);
        r.put("tahun", 2026);
        r.put("npa", npa);
        r.put("nama_lengkap", "Fulanah Uji");
        r.put("email", "fulanah@contoh.test");
        r.put("no_telpon", "081200000000");
        r.put("tempat", "Aula Contoh");
        r.put("tanggal", "2026-12-05 00:00:00");
        return r;
    }

    @Test
    void nomorMarufMengikutiFormatLama() {
        assertThat(EsyahadahService.nomor(JenisSyahadah.MARUF, syahadah(1, "21.0101"))).isEqualTo("000081/A.6.2/M/B.3-C.1/12/2026");
        assertThat(EsyahadahService.nomor(JenisSyahadah.PKP1, syahadah(1, "21.0101"))).isEqualTo("81");
    }

    @Test
    void terbitBaruMenaikkanCounterDanMenyimpanTanggalSebagaiTeks() {
        when(jdbc.queryForList(contains("from t_esyahadah_maruf where id_anggota"), eq("A1"))).thenReturn(List.of());
        when(jdbc.queryForList(contains("from t_temp_last_no_urut_esyahadah order by id limit 1 for update")))
                .thenReturn(List.of(Map.of("id", 1, "counter", 80)));
        when(jdbc.queryForObject(contains("select max(id) from t_esyahadah_maruf"), eq(Long.class), eq("A1"))).thenReturn(9L);

        long id = service.terbitkan(JenisSyahadah.MARUF, "A1", "Aula Contoh", LocalDate.of(2026, 12, 5));

        assertThat(id).isEqualTo(9L);
        verify(jdbc).update(contains("update t_temp_last_no_urut_esyahadah set counter = ?"), eq(81), anyInt(), eq("A1"), eq(1));
        verify(jdbc).update(contains("insert into t_esyahadah_maruf"), eq("A1"), eq(2026), eq(12), eq("81"), eq("Aula Contoh"),
                eq("2026-12-05"), any(), any());
    }

    @Test
    void terbitUlangMemakaiNomorLama() {
        when(jdbc.queryForList(contains("from t_esyahadah_pkp1 where id_pkp1"), eq("7"))).thenReturn(List.of(Map.of("id", 4L)));

        assertThat(service.terbitkan(JenisSyahadah.PKP1, "7", null, null)).isEqualTo(4L);
        verify(jdbc, never()).queryForList(contains("for update"));
        verify(jdbc, never()).update(contains("insert into"), any(Object[].class));
    }

    @Test
    void kirimMelampirkanPdfDanWhatsAppTanpaTautan() {
        Map<String, Object> r = syahadah(3, "21.0101");
        r.putAll(Map.of("kepemimpinan", "A", "manajemen_organisasi", "B", "teknik_menyelesaikan_masalah", "D"));
        when(jdbc.queryForList(contains("from t_esyahadah_pkp1 e"), eq(3L))).thenReturn(List.of(r));
        when(pdf.buat(any())).thenReturn(new byte[]{1, 2});

        service.kirim(JenisSyahadah.PKP1, 3L, true);

        verify(mailService).sendHtmlEmailWithAttachment(eq("fulanah@contoh.test"), eq("Informasi Hasil PKP"), contains("belum memenuhi"),
                eq("E-Syahadah_Pkp1_Fulanah_Uji.pdf"), eq(new byte[]{1, 2}), eq("application/pdf"));
        verify(whatsAppService).sendWelcomeNotification(eq("081200000000"), contains("Informasi Hasil PKP"));
        assertThat(EsyahadahService.pesanWa(JenisSyahadah.PKP1, "Fulanah", "21.0101", true))
                .contains("LULUS").doesNotContain("http");
    }

    @Test
    void tamLulusMencatatRiwayatTafiqDanMenaikkanLevel() {
        Map<String, Object> p = new HashMap<>(Map.of("id_anggota", "A1", "lokasi", "Aula Contoh",
                "team_building", "A", "trainer_skill", "B", "eksplorasi_minat_bakat", "B", "diskusi", "C"));
        p.put("mulai", java.sql.Date.valueOf("2026-12-01"));
        p.put("selesai", java.sql.Date.valueOf("2026-12-03"));
        when(jdbc.queryForList(contains("from t_pkp2 p join t_anggota c"), eq("7"))).thenReturn(List.of(p));
        when(jdbc.queryForObject(contains("from t_anggota_tafiq"), eq(Integer.class), eq("A1"), eq("TAM"), eq(70L))).thenReturn(0);

        service.catatTafiq(JenisSyahadah.TAM, "7", 70L);

        verify(jdbc).update(contains("insert into t_anggota_tafiq"), eq("A1"), eq(java.sql.Date.valueOf("2026-12-01")),
                eq(java.sql.Date.valueOf("2026-12-03")), eq("Aula Contoh"), eq(70L), eq("TAM"));
        verify(jdbc).update(contains("update t_anggota set level_tafiq = greatest"), eq(3), eq("A1"));
    }

    @Test
    void pkpTidakLulusTidakMengubahTafiq() {
        Map<String, Object> p = new HashMap<>(Map.of("id_anggota", "A1", "lokasi", "Aula",
                "kepemimpinan", "A", "manajemen_organisasi", "B", "teknik_menyelesaikan_masalah", "D"));
        when(jdbc.queryForList(contains("from t_pkp1 p join t_anggota c"), eq("8"))).thenReturn(List.of(p));

        service.catatTafiq(JenisSyahadah.PKP1, "8", 50L);

        verify(jdbc, never()).update(contains("t_anggota_tafiq"), any(Object[].class));
        verify(jdbc, never()).update(contains("update t_anggota set level_tafiq"), any(Object[].class));
    }

    @Test
    void templatBelumAdaTidakMengirimEmailMaupunWhatsApp() {
        Map<String, Object> r = syahadah(5, "21.0101");
        r.putAll(Map.of("team_building", "A", "trainer_skill", "A", "eksplorasi_minat_bakat", "A", "diskusi", "A"));
        when(jdbc.queryForList(contains("from t_esyahadah_pkp2 e"), eq(5L))).thenReturn(List.of(r));
        when(pdf.buat(any())).thenThrow(new BusinessException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "LATAR_BELUM_ADA", "belum"));

        assertThatThrownBy(() -> service.kirim(JenisSyahadah.TAM, 5L, true)).hasMessageContaining("belum");
        org.mockito.Mockito.verifyNoInteractions(mailService, whatsAppService);
        assertThat(EsyahadahService.subjek(JenisSyahadah.TAM, true)).isEqualTo("Selamat Anti Lulus TAM");
        assertThat(EsyahadahService.pesanWa(JenisSyahadah.TAM, "Fulanah", "21.0101", true)).contains("Tadrib Al-Mudarrib (TAM)");
    }

    @Test
    void whatsAppTetapDikirimWalauEmailGagal() {
        when(jdbc.queryForList(contains("from t_esyahadah_pramaruf e"), eq(4L))).thenReturn(List.of(syahadah(4, null)));
        when(pdf.buat(any())).thenReturn(new byte[]{1});
        org.mockito.Mockito.doThrow(new RuntimeException("Failed to send email")).when(mailService)
                .sendHtmlEmailWithAttachment(any(), any(), any(), any(), any(), any());

        assertThatThrownBy(() -> service.kirim(JenisSyahadah.PRAMARUF, 4L, true)).hasMessageContaining("Failed to send email");
        verify(whatsAppService).sendWelcomeNotification(eq("081200000000"), contains("Pra-Maruf"));
    }

    @Test
    void pemilikBolehMengunduhMilikSendiriTanpaIzinAdmin() {
        when(jdbc.queryForList(contains("from t_esyahadah_maruf where id_anggota"), eq("A1"))).thenReturn(List.of(Map.of("id", 1L)));
        when(jdbc.queryForList(contains("from t_esyahadah_maruf e"), eq(1L))).thenReturn(List.of(syahadah(1, "21.0101")));
        when(pdf.buat(any())).thenReturn(new byte[]{9});

        EsyahadahService.Unduhan u = service.unduh(jwt("21.0101"), JenisSyahadah.MARUF, "A1");

        assertThat(u.isi()).containsExactly(9);
        assertThat(u.nama()).isEqualTo("E-Syahadah_Maruf_Fulanah_Uji.pdf");
        verifyNoInteractions(cakupanAnggota);

        assertThatThrownBy(() -> service.unduh(jwt("21.0999"), JenisSyahadah.MARUF, "A1"))
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void terbitManualPraMarufHarusSudahDisetujuiPp() {
        when(cakupanAnggota.dari(any())).thenReturn(PP);
        Map<String, Object> m = new HashMap<>(Map.of("id_muhadloroh", 5L, "status", "APPROVED_BY_PW"));
        when(jdbc.queryForList(contains("from t_muhadloroh c"), eq("5"))).thenReturn(List.of(m));

        assertThatThrownBy(() -> service.terbitkanManual(jwt("21.0002", "muhadloroh.update"), JenisSyahadah.PRAMARUF, "5", null))
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode()).isEqualTo("BELUM_DISETUJUI_PP"));
    }

    @Test
    void terbitManualMarufBaruWajibTempatDanTanggal() {
        when(cakupanAnggota.dari(any())).thenReturn(PP);
        when(jdbc.queryForList(contains("from t_anggota c"), eq("A1"))).thenReturn(List.of(Map.of("id_anggota", "A1")));
        when(jdbc.queryForList(contains("from t_esyahadah_maruf where id_anggota"), eq("A1"))).thenReturn(List.of());

        assertThatThrownBy(() -> service.terbitkanManual(jwt("21.0002", "anggota.update_all"), JenisSyahadah.MARUF, "A1",
                new TerbitRequest(" ", null)))
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode()).isEqualTo("DATA_MARUF_KURANG"));
    }

    @Test
    void csvMarufHanyaPpDanMelewatiBarisTidakValid() {
        when(cakupanAnggota.dari(any())).thenReturn(PD);
        assertThatThrownBy(() -> service.unggahCsvMaruf(jwt("21.0002", "anggota.update_pd"), csv("no,npa\n1,21.0101,X,05122026\n")))
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode()).isEqualTo("KHUSUS_PP"));

        when(cakupanAnggota.dari(any())).thenReturn(PP);
        when(jdbc.queryForList(contains("from t_anggota where npa"), eq("99.9999"))).thenReturn(List.of());

        CsvMarufHasilDto h = service.unggahCsvMaruf(jwt("21.0002", "anggota.update_all"),
                csv("\uFEFFno,npa,tempat,tanggal\n1,,Aula,05122026\n2,21.0101,Aula,31132026\n3,99.9999,\"Aula, Bandung\",05122026\n"));

        assertThat(h.diterbitkan()).isEmpty();
        assertThat(h.dilewati()).extracting(CsvMarufHasilDto.Lewat::baris).containsExactly(2, 3, 4);
        assertThat(h.dilewati().get(2).alasan()).contains("tidak dikenal");
    }

    @Test
    void tanggalCsvMenerimaFormatLamaDanIso() {
        assertThat(EsyahadahService.tanggalCsv("05122026")).isEqualTo(LocalDate.of(2026, 12, 5));
        assertThat(EsyahadahService.tanggalCsv("5122026")).isEqualTo(LocalDate.of(2026, 12, 5));
        assertThat(EsyahadahService.tanggalCsv("2026-12-05")).isEqualTo(LocalDate.of(2026, 12, 5));
        assertThat(EsyahadahService.tanggalCsv("kemarin")).isNull();
        assertThat(EsyahadahService.tampilTanggal("2026-12-05 00:00:00")).isEqualTo("5 Desember 2026");
        assertThat(EsyahadahService.pecah("1;21.0101;\"Aula; Bandung\";05122026", ';')).containsExactly("1", "21.0101", "Aula; Bandung", "05122026");
    }

    private static ByteArrayInputStream csv(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }
}

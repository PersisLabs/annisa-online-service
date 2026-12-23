package id.or.persis.pemudi.annisaservice.service.caang;

import id.or.persis.pemudi.annisaservice.dto.caang.CaangRequest;
import id.or.persis.pemudi.annisaservice.dto.publik.DariPramarufRequest;
import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranCalonRequest;
import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranHasilDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doThrow;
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
 * Time: 06.05
 */
@ExtendWith(MockitoExtension.class)
class PendaftaranCalonServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    CaangService caangService;
    @Mock
    StorageService storage;
    @Mock
    PenjagaPublik penjaga;
    @Mock
    MailService mail;
    @Mock
    WhatsAppService wa;

    PendaftaranCalonService service;

    @BeforeEach
    void setUp() {
        service = new PendaftaranCalonService(jdbc, caangService, storage, penjaga, mail, wa, "https://annisaonline.id");
    }

    static CaangRequest diri() {
        return new CaangRequest("Rahma Contoh", "rahma.contoh@example.com", "Bandung", "2001-02-03", "Mahasiswi", "SINGLE",
                "O", 5, "081234567890", null, "Jl. Contoh 1", "31", "3173", "3173050", "3173050003", null, null, "PC1",
                null, "PJ Contoh", "Bandung", "2026-01-10", "2026-01-12");
    }

    static String foto() throws Exception {
        BufferedImage img = new BufferedImage(600, 600, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
    }

    static PendaftaranCalonRequest req(String foto, List<PendaftaranCalonRequest.Keluarga> keluarga) {
        return new PendaftaranCalonRequest(diri(), foto, keluarga,
                List.of(new PendaftaranCalonRequest.Pendidikan(5, "Universitas Contoh", "Biologi", 2019, 2023, "formal")),
                List.of(), "tok", "");
    }

    static Map<String, Object> kolom() {
        Map<String, Object> k = new LinkedHashMap<>();
        k.put("nama_lengkap", "Rahma Contoh");
        k.put("email", "rahma.contoh@example.com");
        k.put("no_telpon", "081234567890");
        return k;
    }

    @Test
    void daftarCaangMenyimpanFotoBarisRiwayatDanMengirimNotifikasi() throws Exception {
        when(caangService.siapkan(eq(JenisCalon.CAANG), any(), eq(0L))).thenReturn(kolom());
        when(jdbc.queryForObject(eq("select count(*) from t_master_pendidikan where id_tingkat_pendidikan = ?"), eq(Integer.class), eq(5)))
                .thenReturn(1);
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(77L);

        PendaftaranHasilDto h = service.daftar(JenisCalon.CAANG,
                req(foto(), List.of(new PendaftaranCalonRequest.Keluarga("Ayah Contoh", "ayah", "bukan anggota", null, null, null))),
                "10.0.0.1");

        assertThat(h.id()).isEqualTo(77L);
        assertThat(h.status()).isEqualTo("INIT");
        verify(penjaga).periksaKirim("10.0.0.1", "tok", "");
        verify(storage).simpan(startsWith("images/caang/CAANG_RAHMA_CONTOH_"), any(byte[].class), eq("image/jpeg"));
        verify(jdbc).update(startsWith("insert into t_caang (nama_lengkap, email, no_telpon, foto, reg_date, last_updated)"), any(Object[].class));
        verify(jdbc).update(startsWith("insert into t_caang_keluarga (id_caang, nama_keluarga"), eq(77L), eq("Ayah Contoh"), eq("Ayah"),
                eq(null), eq(null), eq(null), eq("Bukan Anggota"));
        verify(jdbc).update(startsWith("insert into t_caang_pendidikan"), eq(77L), eq(5), eq("Universitas Contoh"), eq("Biologi"),
                eq(2019), eq(2023), eq("Formal"));
        verify(wa).sendWelcomeNotification(eq("081234567890"), contains("Calon Anggota (CAANG)"));
        verify(mail).sendHtmlEmail(eq("rahma.contoh@example.com"), eq("Data Calon Anggota Telah Diterima"), contains("Rahma Contoh"));
    }

    @Test
    void pramarufMemakaiFolderMuhadoroh() throws Exception {
        when(caangService.siapkan(eq(JenisCalon.MUHADLOROH), any(), eq(0L))).thenReturn(kolom());
        when(jdbc.queryForObject(eq("select count(*) from t_master_pendidikan where id_tingkat_pendidikan = ?"), eq(Integer.class), eq(5)))
                .thenReturn(1);
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(9L);

        service.daftar(JenisCalon.MUHADLOROH,
                req(foto(), List.of(new PendaftaranCalonRequest.Keluarga("Ibu Contoh", "Ibu", "Anggota", null, null, null))), "ip");

        verify(storage).simpan(startsWith("images/muhadoroh/MUHADLOROH_RAHMA_CONTOH_"), any(byte[].class), eq("image/jpeg"));
        verify(jdbc).update(startsWith("insert into t_muhadloroh_keluarga (id_muhadloroh,"), eq(9L), eq("Ibu Contoh"), eq("Ibu"),
                eq(null), eq(null), eq(null), eq("Anggota"));
        verify(wa).sendWelcomeNotification(eq("081234567890"), contains("Calon Peserta Pra-MARUF"));
    }

    @Test
    void keluargaKosongDitolakSebelumMenyimpanApaPun() {
        when(jdbc.queryForObject(eq("select count(*) from t_master_pendidikan where id_tingkat_pendidikan = ?"), eq(Integer.class), eq(5)))
                .thenReturn(1);
        assertThatThrownBy(() -> service.daftar(JenisCalon.CAANG, req("x", List.of()), "ip"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Data keluarga minimal 1 baris");
        verifyNoInteractions(storage, caangService, wa, mail);
    }

    @Test
    void penyimpananGagalMenghapusFotoLagi() throws Exception {
        when(caangService.siapkan(eq(JenisCalon.CAANG), any(), eq(0L))).thenReturn(kolom());
        when(jdbc.queryForObject(eq("select count(*) from t_master_pendidikan where id_tingkat_pendidikan = ?"), eq(Integer.class), eq(5)))
                .thenReturn(1);
        doThrow(new RuntimeException("db mati")).when(jdbc).update(startsWith("insert into t_caang ("), any(Object[].class));

        assertThatThrownBy(() -> service.daftar(JenisCalon.CAANG,
                req(foto(), List.of(new PendaftaranCalonRequest.Keluarga("Ayah", "Ayah", "Anggota", null, null, null))), "ip"))
                .hasMessage("db mati");
        verify(storage).deleteFile(startsWith("images/caang/CAANG_RAHMA_CONTOH_"));
        verifyNoInteractions(wa, mail);
    }

    @Test
    void validasiRiwayatMengumpulkanSemuaGalat() {
        List<String> galat = new ArrayList<>();
        PendaftaranCalonService.keluarga(List.of(new PendaftaranCalonRequest.Keluarga("", "Paman", "x", -1, null, null)), galat);
        PendaftaranCalonService.organisasi(List.of(new PendaftaranCalonRequest.Organisasi("Org", null, null, 2020, 2010, "")), galat);
        assertThat(galat).hasSize(6);
    }

    @Test
    void cekPramarufBelumDisetujuiPp404() {
        when(jdbc.queryForList(contains("from t_muhadloroh where trim(email) = ? and status = 'APPROVED_BY_PP'"), eq("a@b.co")))
                .thenReturn(List.of());
        assertThatThrownBy(() -> service.cekPramaruf("a@b.co", "ip"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void cekPramarufMenyamarkanNomorHp() {
        when(jdbc.queryForList(contains("status = 'APPROVED_BY_PP'"), eq("a@b.co")))
                .thenReturn(List.of(Map.of("id_muhadloroh", 3, "nama_lengkap", "Siti Contoh", "email", "a@b.co", "no_telpon", "081234567881")));
        when(jdbc.queryForObject(eq("select count(*) from t_caang where email = ?"), eq(Integer.class), eq("a@b.co"))).thenReturn(0);
        var d = service.cekPramaruf("a@b.co", "ip");
        assertThat(d.nama()).isEqualTo("Siti Contoh");
        assertThat(d.telepon()).isEqualTo("0812****7881");
        assertThat(d.sudahCaang()).isFalse();
    }

    @Test
    void dariPramarufDitolakBilaSudahCaang() {
        when(jdbc.queryForList(contains("status = 'APPROVED_BY_PP'"), eq("a@b.co")))
                .thenReturn(List.of(Map.of("id_muhadloroh", 3, "nama_lengkap", "Siti", "email", "a@b.co", "no_telpon", "0812")));
        when(jdbc.queryForObject(eq("select count(*) from t_caang where email = ?"), eq(Integer.class), eq("a@b.co"))).thenReturn(1);
        assertThatThrownBy(() -> service.dariPramaruf(new DariPramarufRequest("a@b.co", null, null, null, "t", null), "ip"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getErrorCode()).isEqualTo("SUDAH_CAANG"));
        verify(jdbc, never()).update(startsWith("insert into t_caang"), any(Object[].class));
    }

    @Test
    void dariPramarufMenyalinDataFotoDanRiwayat() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id_muhadloroh", 3);
        m.put("nama_lengkap", "Siti Contoh");
        m.put("email", "a@b.co");
        m.put("no_telpon", "081234567881");
        m.put("foto", "MUHADLOROH_SITI.JPG");
        m.put("status", "APPROVED_BY_PP");
        m.put("tempat_maruf", "BANDUNG");
        m.put("mulai", "2026-01-10");
        m.put("selesai", "2026-01-12");
        when(jdbc.queryForList(contains("status = 'APPROVED_BY_PP'"), eq("a@b.co"))).thenReturn(List.of(m));
        when(jdbc.queryForObject(eq("select count(*) from t_caang where email = ?"), eq(Integer.class), eq("a@b.co"))).thenReturn(0);
        when(storage.downloadFile("images/muhadoroh/MUHADLOROH_SITI.JPG")).thenReturn(new byte[]{1, 2});
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(50L);

        var h = service.dariPramaruf(new DariPramarufRequest("a@b.co", "garut", "2026-02-01", "2026-02-03", "t", ""), "ip");

        assertThat(h.id()).isEqualTo(50L);
        assertThat(h.status()).isEqualTo("APPROVED_BY_PP");
        verify(storage).simpan(eq("images/caang/MUHADLOROH_SITI.JPG"), any(byte[].class), anyString());
        verify(jdbc).update(contains("from t_muhadloroh where id_muhadloroh = ?"), eq("MUHADLOROH_SITI.JPG"), any(), any(),
                eq("GARUT"), eq("2026-02-01"), eq("2026-02-03"), eq(3L));
        verify(jdbc).update(contains("insert into t_caang_keluarga"), eq(50L), eq(3L));
        verify(jdbc).update(contains("insert into t_caang_pendidikan"), eq(50L), eq(3L));
        verify(jdbc).update(contains("insert into t_caang_organisasi"), eq(50L), eq(3L));
        verify(wa).sendWelcomeNotification(eq("081234567881"), contains("Syukron Katsiron Anti telah input data CAANG"));
    }

    @Test
    void samarkanNomor() {
        assertThat(PendaftaranCalonService.samarkan("081234567881")).isEqualTo("0812****7881");
        assertThat(PendaftaranCalonService.samarkan("1234")).isEqualTo("****");
    }
}

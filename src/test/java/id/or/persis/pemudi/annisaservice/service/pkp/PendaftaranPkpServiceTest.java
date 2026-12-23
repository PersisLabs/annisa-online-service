package id.or.persis.pemudi.annisaservice.service.pkp;

import id.or.persis.pemudi.annisaservice.dto.publik.PendaftaranPkpRequest;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.lenient;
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
 * Time: 06.11
 */
@ExtendWith(MockitoExtension.class)
class PendaftaranPkpServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    StorageService storage;
    @Mock
    PenjagaPublik penjaga;
    @Mock
    MailService mail;
    @Mock
    WhatsAppService wa;

    PendaftaranPkpService service;

    @BeforeEach
    void setUp() {
        service = new PendaftaranPkpService(jdbc, storage, penjaga, mail, wa);
    }

    static Map<String, Object> anggota(String status) {
        Map<String, Object> a = new HashMap<>();
        a.put("npa", "21.0099");
        a.put("nama_lengkap", "Siti Contoh");
        a.put("email", "siti.contoh@example.com");
        a.put("no_telpon", "081234567881");
        a.put("status_aktif", status);
        a.put("nama_pc", "PC Contoh");
        return a;
    }

    void adaAnggota(String status) {
        when(jdbc.queryForList(contains("from t_anggota a"), eq("21.0099"))).thenReturn(List.of(anggota(status)));
    }

    static final PendaftaranPkpService.Berkas REKOM = new PendaftaranPkpService.Berkas("Surat Rekom.pdf", new byte[]{1});
    static final PendaftaranPkpService.Berkas BUKTI = new PendaftaranPkpService.Berkas("bukti.PNG", new byte[]{2});

    @Test
    void cekAnggotaTanpaEmailDanHpTersamar() {
        adaAnggota("ACTIVE");
        var d = service.cekAnggota(" 21.0099 ", "ip");
        assertThat(d.nama()).isEqualTo("Siti Contoh");
        assertThat(d.pc()).isEqualTo("PC Contoh");
        assertThat(d.telepon()).isEqualTo("0812****7881");
        verify(penjaga).periksaCek("ip");
    }

    @Test
    void anggotaTidakAktifDitolak() {
        adaAnggota("NON ACTIVE");
        assertThatThrownBy(() -> service.cekAnggota("21.0099", "ip"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getErrorCode()).isEqualTo("BUKAN_ANGGOTA_AKTIF"));
    }

    @Test
    void npaSalahFormatDitolak() {
        assertThatThrownBy(() -> service.cekAnggota("210099", "ip")).hasMessageContaining("Format NPA");
    }

    @Test
    void daftarPkpMenyimpanDanMengirimNotifikasi() {
        adaAnggota("ACTIVE");
        when(jdbc.queryForList(startsWith("select status, kepemimpinan"), eq("21.0099"))).thenReturn(List.of());
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(12L);

        var h = service.daftar(JenisPkp.PKP1, new PendaftaranPkpRequest("21.0099", " Bandung ", "2027-01-10", null, "tok", ""), null, null, "ip");

        assertThat(h.id()).isEqualTo(12L);
        assertThat(h.email()).isEqualTo("si***@example.com");
        verify(penjaga).periksaKirim("ip", "tok", "");
        verify(jdbc).update(startsWith("insert into t_pkp1"), eq("21.0099"), eq("Bandung"), eq("2027-01-10"), any(), any());
        verify(wa).sendWelcomeNotification(eq("081234567881"), contains("peserta PKP"));
        verify(mail).sendHtmlEmail(eq("siti.contoh@example.com"), eq("Registrasi Peserta PKP"), contains("Siti Contoh"));
        verifyNoInteractions(storage);
    }

    @Test
    void pendaftaranMasihDiprosesDitolak() {
        adaAnggota("ACTIVE");
        when(jdbc.queryForList(startsWith("select status, kepemimpinan"), eq("21.0099")))
                .thenReturn(List.of(Map.of("status", "APPROVED_BY_PC")));
        assertThatThrownBy(() -> service.daftar(JenisPkp.PKP1, new PendaftaranPkpRequest("21.0099", "Bandung", "2027-01-10", null, "t", ""), null, null, "ip"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(jdbc, never()).update(startsWith("insert"), any(Object[].class));
    }

    @Test
    void sudahLulusDitolakTapiTidakLulusBolehUlang() {
        adaAnggota("ACTIVE");
        Map<String, Object> lulus = new HashMap<>(Map.of("status", "APPROVED_BY_PP", "kepemimpinan", "A", "manajemen_organisasi", "B",
                "teknik_menyelesaikan_masalah", "B"));
        when(jdbc.queryForList(startsWith("select status, kepemimpinan"), eq("21.0099"))).thenReturn(List.of(lulus));
        assertThatThrownBy(() -> service.daftar(JenisPkp.PKP1, new PendaftaranPkpRequest("21.0099", "Bandung", "2027-01-10", null, "t", ""), null, null, "ip"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getErrorCode()).isEqualTo("SUDAH_LULUS"));

        Map<String, Object> gagal = new HashMap<>(lulus);
        gagal.put("kepemimpinan", "D");
        when(jdbc.queryForList(startsWith("select status, kepemimpinan"), eq("21.0099"))).thenReturn(List.of(gagal));
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(13L);
        assertThat(service.daftar(JenisPkp.PKP1, new PendaftaranPkpRequest("21.0099", "Bandung", "2027-01-10", null, "t", ""), null, null, "ip").id())
                .isEqualTo(13L);
    }

    @Test
    void daftarTamMenyimpanDuaBerkas() {
        adaAnggota("ACTIVE");
        when(jdbc.queryForList(startsWith("select status, team_building"), eq("21.0099"))).thenReturn(List.of());
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(7L);

        service.daftar(JenisPkp.PKP2, new PendaftaranPkpRequest("21.0099", "Garut", "2027-02-01", "2027-02-03", "t", ""), REKOM, BUKTI, "ip");

        verify(jdbc).update(startsWith("insert into t_pkp2 ("), eq("21.0099"), eq("Garut"), eq("2027-02-01"), eq("2027-02-03"), any(), any());
        verify(storage).simpan(startsWith("tam_file/Surat_Rekom_"), any(byte[].class), eq("application/pdf"));
        verify(storage).simpan(startsWith("tam_file/bukti_"), any(byte[].class), anyString());
        verify(jdbc).update(startsWith("insert into t_pkp2_file"), eq(7L), eq("Surat_Rekom"), startsWith("Surat_Rekom_"), eq("pdf"), any(), any());
        verify(jdbc).update(startsWith("insert into t_pkp2_file"), eq(7L), eq("bukti"), startsWith("bukti_"), eq("png"), any(), any());
        verify(wa).sendWelcomeNotification(eq("081234567881"), contains("peserta TAM"));
    }

    @Test
    void tamBerkasSalahDitolakSebelumMenyimpan() {
        var exe = new PendaftaranPkpService.Berkas("virus.exe", new byte[]{1});
        var besar = new PendaftaranPkpService.Berkas("b.jpg", new byte[PendaftaranPkpService.MAKS_BERKAS + 1]);
        assertThatThrownBy(() -> service.daftar(JenisPkp.PKP2, new PendaftaranPkpRequest("21.0099", "Garut", "2027-02-05", "2027-02-03", "t", ""), exe, besar, "ip"))
                .hasMessageContaining("Tanggal selesai tidak boleh")
                .hasMessageContaining("Surat rekomendasi harus berupa PDF atau Word")
                .hasMessageContaining("Bukti transfer maksimal 5 MB");
        assertThatThrownBy(() -> service.daftar(JenisPkp.PKP2, new PendaftaranPkpRequest("21.0099", "Garut", "2027-02-01", "2027-02-03", "t", ""), null, BUKTI, "ip"))
                .hasMessageContaining("Surat rekomendasi wajib diunggah");
        verifyNoInteractions(storage, wa, mail);
    }

    @Test
    void gagalSimpanBerkasKeduaMenghapusYangPertama() {
        adaAnggota("ACTIVE");
        when(jdbc.queryForList(startsWith("select status, team_building"), eq("21.0099"))).thenReturn(List.of());
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(7L);
        lenient().doThrow(new RuntimeException("s3 mati")).when(storage).simpan(startsWith("tam_file/bukti_"), any(byte[].class), anyString());

        assertThatThrownBy(() -> service.daftar(JenisPkp.PKP2, new PendaftaranPkpRequest("21.0099", "Garut", "2027-02-01", "2027-02-03", "t", ""), REKOM, BUKTI, "ip"))
                .isInstanceOf(BusinessException.class);
        verify(storage).deleteFile(startsWith("tam_file/Surat_Rekom_"));
        verifyNoInteractions(wa, mail);
    }

    @Test
    void namaBerkasDibersihkan() {
        assertThat(PendaftaranPkpService.dasar("C:\\dok\\surat rekom (1).final.pdf")).isEqualTo("surat_rekom_1_final");
        assertThat(PendaftaranPkpService.dasar("../../.pdf")).isEqualTo("berkas");
        assertThat(PendaftaranPkpService.ekstensi("A.DOCX")).isEqualTo("docx");
    }
}

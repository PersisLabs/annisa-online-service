package id.or.persis.pemudi.annisaservice.service.ajuan;

import id.or.persis.pemudi.annisaservice.dto.publik.PengajuanPublikRequest;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.lenient;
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
 * Time: 06.42
 */
@ExtendWith(MockitoExtension.class)
class PengajuanPublikServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    StorageService storage;
    @Mock
    PenjagaPublik penjaga;
    @Mock
    MailService mail;

    PengajuanPublikService service;

    static final PengajuanPublikService.Berkas EXCEL = new PengajuanPublikService.Berkas("Daftar Peserta.xlsx", new byte[]{1});
    static final PengajuanPublikService.Berkas BUKTI = new PengajuanPublikService.Berkas("transfer.jpg", new byte[]{2});

    @BeforeEach
    void setUp() {
        service = new PengajuanPublikService(jdbc, storage, penjaga, mail);
    }

    static PengajuanPublikRequest req(String jenis) {
        return new PengajuanPublikRequest(jenis, "21.0099", "Siti Contoh", "siti@example.com", "0812-3456 7881", "2027-01-10", 12, "tok", "");
    }

    void npaAda(int n) {
        when(jdbc.queryForObject(eq("select count(*) from t_anggota where npa = ? and deleted_at is null"), eq(Integer.class), eq("21.0099")))
                .thenReturn(n);
    }

    @Test
    void registrasiCaangMenyimpanBarisDanBerkasPolaLama() {
        npaAda(1);
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(40L);

        var h = service.registrasi(req("caang"), List.of(EXCEL), List.of(BUKTI), "ip");

        assertThat(h.id()).isEqualTo(40L);
        assertThat(h.status()).isEqualTo("SUBMITTED");
        verify(penjaga).periksaKirim("ip", "tok", "");
        verify(jdbc).update(startsWith("insert into t_rekap_caang (npa,"), eq("21.0099"), eq("Siti Contoh"), eq("siti@example.com"),
                eq("081234567881"), eq("12"), eq("2027-01-10"), any(), any());
        verify(storage).simpan(startsWith("registrasi/Daftar_Peserta/Daftar_Peserta_"), any(byte[].class), anyString());
        verify(storage).simpan(startsWith("registrasi/transfer/transfer_"), any(byte[].class), eq("image/jpeg"));
        verify(jdbc).update(startsWith("insert into t_rekap_caang_file (rekap_caang_id,"), eq(40L), eq("Daftar_Peserta"),
                startsWith("Daftar_Peserta_"), eq("excel"), any(), any());
        verify(jdbc).update(startsWith("insert into t_rekap_caang_file (rekap_caang_id,"), eq(40L), eq("transfer"),
                startsWith("transfer_"), eq("image"), any(), any());
        verify(mail).sendHtmlEmail(eq("siti@example.com"), eq("Data Ajuan Calon Anggota Telah Diterima"), contains("Rekap Ajuan"));
    }

    @Test
    void registrasiPramarufKeTabelRekapMuhadloroh() {
        npaAda(1);
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(3L);
        service.registrasi(req("PRAMARUF"), List.of(EXCEL), List.of(BUKTI), "ip");
        verify(jdbc).update(startsWith("insert into t_rekap_muhadloroh (npa,"), any(Object[].class));
        verify(jdbc).update(startsWith("insert into t_rekap_muhadloroh_file (rekap_muhadloroh_id,"), eq(3L), any(), any(), eq("excel"), any(), any());
    }

    @Test
    void heregistrasiTanpaExcelBoleh() {
        npaAda(1);
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(9L);
        service.heregistrasi(req(null), List.of(), List.of(BUKTI), "ip");
        verify(jdbc).update(startsWith("insert into t_her_registration (npa,"), eq("21.0099"), eq("Siti Contoh"), eq("siti@example.com"),
                eq("081234567881"), any(), any());
        verify(storage).simpan(startsWith("heregistrasi/transfer/transfer_"), any(byte[].class), anyString());
        verify(mail).sendHtmlEmail(eq("siti@example.com"), eq("Heregistrasi Telah Diproses"), contains("Heregistrasi Anggota"));
    }

    @Test
    void validasiDikumpulkanSebelumMenyimpan() {
        var salahReq = new PengajuanPublikRequest("caang", "", "", "bukan-email", "12", "2027-13-40", 0, "t", "");
        var exe = new PengajuanPublikService.Berkas("data.exe", new byte[]{1});
        assertThatThrownBy(() -> service.registrasi(salahReq, List.of(exe), List.of(), "ip"))
                .hasMessageContaining("NPA wajib")
                .hasMessageContaining("Email tidak valid")
                .hasMessageContaining("Nomor HP tidak valid")
                .hasMessageContaining("Tanggal pelaksanaan tidak valid")
                .hasMessageContaining("Jumlah peserta minimal 1")
                .hasMessageContaining("Daftar peserta (Excel) harus berupa XLS")
                .hasMessageContaining("Bukti transfer wajib diunggah");
        verifyNoInteractions(storage, mail);
    }

    @Test
    void terlaluBanyakAtauTerlaluBesarDitolak() {
        var besar = new PengajuanPublikService.Berkas("b.png", new byte[PengajuanPublikService.MAKS_BERKAS + 1]);
        assertThatThrownBy(() -> service.heregistrasi(req(null), Collections.nCopies(6, EXCEL), List.of(besar), "ip"))
                .hasMessageContaining("maksimal 5 berkas")
                .hasMessageContaining("maksimal 5 MB");
    }

    @Test
    void jenisDanNpaTidakDikenal() {
        assertThatThrownBy(() -> service.registrasi(req("lain"), List.of(EXCEL), List.of(BUKTI), "ip")).hasMessageContaining("Jenis registrasi");
        npaAda(0);
        assertThatThrownBy(() -> service.registrasi(req("caang"), List.of(EXCEL), List.of(BUKTI), "ip"))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND))
                .hasMessage("NPA yang anda masukan tidak dikenali sistem.");
    }

    @Test
    void gagalS3MenghapusBerkasYangSudahTersimpan() {
        npaAda(1);
        when(jdbc.queryForObject(eq("select last_insert_id()"), eq(Long.class))).thenReturn(40L);
        lenient().doThrow(new RuntimeException("s3 mati")).when(storage).simpan(startsWith("registrasi/transfer/"), any(byte[].class), anyString());
        assertThatThrownBy(() -> service.registrasi(req("caang"), List.of(EXCEL), List.of(BUKTI), "ip")).isInstanceOf(BusinessException.class);
        verify(storage).deleteFile(startsWith("registrasi/Daftar_Peserta/Daftar_Peserta_"));
        verifyNoInteractions(mail);
    }
}

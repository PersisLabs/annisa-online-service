package id.or.persis.pemudi.annisaservice.service.ajuan;

import id.or.persis.pemudi.annisaservice.dto.ajuan.AjuanDto;
import id.or.persis.pemudi.annisaservice.dto.ajuan.SetujuiAjuanDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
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
import static org.mockito.Mockito.when;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 05.23
 */
@ExtendWith(MockitoExtension.class)
class AjuanServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    StorageService storage;
    @Mock
    MailService mail;

    private AjuanService service;

    @BeforeEach
    void setUp() {
        service = new AjuanService(jdbc, storage, mail);
    }

    private static Jwt jwt(List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0101")
                .claim("roles", List.of("admin_pp")).claim("permissions", permissions).build();
    }

    private static String kode(Throwable e) {
        return ((BusinessException) e).getErrorCode();
    }

    /** Excel uji: baris judul lalu (NPA, nama, email); NPA kedua tersimpan sebagai angka. */
    static byte[] excel() throws IOException {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet s = wb.createSheet("Daftar");
            Row h = s.createRow(0);
            h.createCell(0).setCellValue("NPA");
            h.createCell(2).setCellValue("Email");
            Row a = s.createRow(1);
            a.createCell(0).setCellValue("21.0101");
            a.createCell(2).setCellValue("fulanah@contoh.id");
            Row b = s.createRow(2);
            b.createCell(0).setCellValue(22.0005);
            b.createCell(2).setCellValue("bukan-email");
            Row c = s.createRow(3);
            c.createCell(0).setCellValue("99.9999");
            Row d = s.createRow(4);
            d.createCell(0).setCellValue("teks bebas");
            wb.write(out);
            return out.toByteArray();
        }
    }

    private static Map<String, Object> ajuan(String status) {
        Map<String, Object> r = new HashMap<>();
        r.put("id", 7L);
        r.put("email", "pengaju@contoh.id");
        r.put("status", status);
        r.put("path_folder", "berkas_uji");
        r.put("path_excel", "daftar.xlsx");
        return r;
    }

    @Test
    void excelHeregistrasiMembacaNpaDanEmailSepertiAplikasiLama() throws IOException {
        ExcelHeregistrasi.Isi isi = ExcelHeregistrasi.baca(excel());
        assertThat(isi.npa()).containsExactly("21.0101", "22.0005", "99.9999");
        assertThat(isi.email()).containsExactly("fulanah@contoh.id");
    }

    @Test
    void rekapPramarufMemakaiIzinUpdateKarenaTakAdaApprove() {
        assertThat(JenisAjuan.REKAP_MUHADLOROH.izin("approve")).isEqualTo("rekapmuhadloroh.update");
        assertThat(JenisAjuan.REKAP_MUHADLOROH.izin("read")).isEqualTo("rekapmuhadloroh.read");
        assertThat(JenisAjuan.REKAP_CAANG.izin("approve")).isEqualTo("rekapcaang.approve");
        assertThat(JenisAjuan.REKAP_MUHADLOROH.rekap()).isTrue();
        assertThat(JenisAjuan.HEREGISTRASI.rekap()).isFalse();
    }

    @Test
    void kunciS3MengikutiFolderLama() {
        assertThat(JenisAjuan.HEREGISTRASI.kunci("bukti", "a.png")).isEqualTo("heregistrasi/bukti/a.png");
        assertThat(JenisAjuan.REKAP_CAANG.kunci(null, "a.xlsx")).isEqualTo("registrasi/a.xlsx");
        assertThat(AjuanService.tipeKonten("Daftar.XLSX")).contains("spreadsheetml");
    }

    @Test
    void daftarMenggabungkanBerkasKolomLamaDanTabelBerkas() {
        Map<String, Object> r = ajuan("SUBMITTED");
        r.put("path_image", "bukti.png");
        r.put("jumlah", "12 orang");
        AjuanDto d = AjuanService.dto(r, List.of(new AjuanDto.Berkas("3", "excel", "tambahan.xlsx")));
        assertThat(d.berkas()).extracting(AjuanDto.Berkas::id).containsExactly("excel", "foto", "3");
        assertThat(d.jumlah()).isEqualTo(12);
    }

    @Test
    void setujuiHeregistrasiMenandaiAnggotaSudahBayarDanMelaporkanNpaAsing() throws IOException {
        when(jdbc.queryForList(contains("from t_her_registration where"), eq(7L))).thenReturn(List.of(ajuan("SUBMITTED")));
        when(jdbc.queryForList(contains("filetype = 'excel'"), eq(7L))).thenReturn(List.of());
        when(storage.downloadFile("heregistrasi/berkas_uji/daftar.xlsx")).thenReturn(excel());
        when(jdbc.queryForList(contains("from t_anggota"), eq(String.class), any(Object[].class)))
                .thenReturn(List.of("21.0101", "22.0005"));
        when(jdbc.update(contains("status_her = 'SUDAH_BAYAR'"), any(Object[].class))).thenReturn(2);

        SetujuiAjuanDto h = service.setujui(jwt(List.of("herregistrasi.approve")), JenisAjuan.HEREGISTRASI, 7L);

        assertThat(h.status()).isEqualTo("APPROVED");
        assertThat(h.anggotaDiperbarui()).isEqualTo(2);
        assertThat(h.npaTidakDikenal()).containsExactly("99.9999");
        verify(jdbc).update(contains("set status = ?"), eq("APPROVED"), any(), eq(7L));
        verify(mail).sendHtmlEmail(eq("fulanah@contoh.id"), eq("Heregistrasi Berhasil"), anyString());
        verify(mail).sendHtmlEmail(eq("pengaju@contoh.id"), eq("Heregistrasi Berhasil"), anyString());
    }

    @Test
    void heregistrasiGagalBilaTakSatuPunNpaDikenalDanStatusTidakBerubah() throws IOException {
        when(jdbc.queryForList(contains("from t_her_registration where"), eq(7L))).thenReturn(List.of(ajuan("SUBMITTED")));
        when(jdbc.queryForList(contains("filetype = 'excel'"), eq(7L))).thenReturn(List.of());
        when(storage.downloadFile(anyString())).thenReturn(excel());
        when(jdbc.queryForList(contains("from t_anggota"), eq(String.class), any(Object[].class))).thenReturn(List.of());

        assertThatThrownBy(() -> service.setujui(jwt(List.of("herregistrasi.approve")), JenisAjuan.HEREGISTRASI, 7L))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("NPA_TIDAK_DIKENAL"));
        verify(jdbc, never()).update(contains("set status = ?"), any(Object[].class));
    }

    @Test
    void berkasS3HilangMenjadi404DanGangguanAksesMenjadi503() {
        when(jdbc.queryForList(contains("from t_her_registration where"), eq(7L))).thenReturn(List.of(ajuan("SUBMITTED")));
        when(storage.downloadFile(anyString()))
                .thenThrow(NoSuchKeyException.builder().statusCode(404).message("NoSuchKey").build())
                .thenThrow(S3Exception.builder().statusCode(403).message("InvalidAccessKeyId").build());
        assertThatThrownBy(() -> service.unduh(jwt(List.of("herregistrasi.read")), JenisAjuan.HEREGISTRASI, 7L, "excel"))
                .satisfies(e -> {
                    assertThat(kode(e)).isEqualTo("BERKAS_TIDAK_ADA");
                    assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                });
        // Kredensial/izin S3 bermasalah bukan "berkas tidak ada".
        assertThatThrownBy(() -> service.unduh(jwt(List.of("herregistrasi.read")), JenisAjuan.HEREGISTRASI, 7L, "excel"))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("PENYIMPANAN_TIDAK_TERSEDIA"));
    }

    @Test
    void rekapHanyaDiprosesSekaliDanButuhIzin() {
        assertThatThrownBy(() -> service.setujui(jwt(List.of("rekapcaang.read")), JenisAjuan.REKAP_CAANG, 7L))
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        when(jdbc.queryForList(contains("from t_rekap_caang where"), eq(7L))).thenReturn(List.of(ajuan("APPROVED")));
        assertThatThrownBy(() -> service.tolak(jwt(List.of("rekapcaang.setstatus")), JenisAjuan.REKAP_CAANG, 7L))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("AJUAN_SUDAH_DIPROSES"));
    }

    @Test
    void tolakRekapMengirimEmailPenolakan() {
        when(jdbc.queryForList(contains("from t_rekap_caang where"), eq(7L))).thenReturn(List.of(ajuan("SUBMITTED")));
        service.tolak(jwt(List.of("rekapcaang.setstatus")), JenisAjuan.REKAP_CAANG, 7L);
        verify(jdbc).update(contains("set status = ?"), eq("REJECTED"), any(), eq(7L));
        verify(mail).sendHtmlEmail(eq("pengaju@contoh.id"), eq("Registrasi Ditolak"), contains("Registrasi Anti ditolak"));
    }
}

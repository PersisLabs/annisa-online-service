package id.or.persis.pemudi.annisaservice.service.dokumen;

import id.or.persis.pemudi.annisaservice.dto.dokumen.DokumenDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;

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
 * Time: 05.14
 */
@ExtendWith(MockitoExtension.class)
class DokumenServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    StorageService storage;

    private DokumenService service;

    @BeforeEach
    void setUp() {
        service = new DokumenService(jdbc, storage);
    }

    private static Jwt jwt(String... roles) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0101").claim("roles", List.of(roles)).build();
    }

    private static Map<String, Object> dok(long id, String path) {
        Map<String, Object> r = new HashMap<>();
        r.put("id", id);
        r.put("path", path);
        r.put("filetype", "pdf");
        r.put("id_anggota", "A1");
        r.put("npa", "21.0101");
        r.put("nama_lengkap", "Fulanah Uji");
        r.put("dibuat", "2026-12-24 05:00:00");
        return r;
    }

    @Test
    void namaBerkasDibersihkanDanAwalanWaktuDisembunyikan() {
        assertThat(DokumenService.namaAman("C:\\\\fakepath\\\\Laporan Ta'aruf 2026.pdf")).isEqualTo("Laporan Ta_aruf 2026.pdf");
        assertThat(DokumenService.namaAman("../../rahasia/Surat Édaran.PDF")).isEqualTo("Surat Edaran.PDF");
        assertThatThrownBy(() -> DokumenService.namaAman("tanpa-ekstensi"))
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode()).isEqualTo("NAMA_BERKAS_TIDAK_VALID"));
        assertThat(DokumenService.namaTampil("20261224051400_Surat.pdf")).isEqualTo("Surat.pdf");
        assertThat(DokumenService.namaTampil("berkas lama.pdf")).isEqualTo("berkas lama.pdf");
    }

    @Test
    void daftarMenandaiIzinHapusSesuaiRole() {
        when(jdbc.queryForList(contains("from t_document d"))).thenReturn(List.of(dok(1, "20261224051400_Surat.pdf")));

        List<DokumenDto> pp = service.daftar(jwt("tasykil_pp"));
        List<DokumenDto> pd = service.daftar(jwt("admin_pd"));

        assertThat(pp.getFirst().nama()).isEqualTo("Surat.pdf");
        assertThat(pp.getFirst().bolehHapus()).isTrue();
        assertThat(pd.getFirst().bolehHapus()).isFalse();
    }

    @Test
    void unggahMenyimpanKeFolderFilesDenganAwalanWaktu() {
        when(jdbc.queryForList(contains("from t_anggota where npa"), eq("21.0101"))).thenReturn(List.of(Map.of("id_anggota", "A1")));
        when(jdbc.queryForObject(contains("select max(id) from t_document"), eq(Long.class), anyString())).thenReturn(5L);
        when(jdbc.queryForList(contains("where d.id = ?"), eq(5L))).thenReturn(List.of(dok(5, "20261224051400_Surat.pdf")));

        DokumenDto d = service.unggah(jwt("anggota"), "Surat.pdf", new byte[]{1, 2, 3});

        assertThat(d.id()).isEqualTo(5L);
        verify(storage).simpan(org.mockito.ArgumentMatchers.matches("files/\\d{14}_Surat\\.pdf"), eq(new byte[]{1, 2, 3}), eq("application/pdf"));
        verify(jdbc).update(contains("insert into t_document"), eq("A1"), org.mockito.ArgumentMatchers.matches("\\d{14}_Surat\\.pdf"),
                eq("pdf"), any(), any());
    }

    @Test
    void unggahMenolakJenisUkuranDanBukanAnggota() {
        assertThatThrownBy(() -> service.unggah(jwt("anggota"), "skrip.exe", new byte[]{1}))
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode()).isEqualTo("JENIS_BERKAS_DITOLAK"));
        assertThatThrownBy(() -> service.unggah(jwt("anggota"), "besar.pdf", new byte[(int) DokumenService.MAKS_BYTE + 1]))
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode()).isEqualTo("BERKAS_TERLALU_BESAR"));
        when(jdbc.queryForList(contains("from t_anggota where npa"), eq("21.0101"))).thenReturn(List.of());
        assertThatThrownBy(() -> service.unggah(jwt("superadmin"), "a.pdf", new byte[]{1}))
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verifyNoInteractions(storage);
    }

    @Test
    void gagalSimpanKePenyimpananTidakMenyisipkanBaris() {
        when(jdbc.queryForList(contains("from t_anggota where npa"), eq("21.0101"))).thenReturn(List.of(Map.of("id_anggota", "A1")));
        doThrow(new RuntimeException("kredensial salah")).when(storage).simpan(anyString(), any(), anyString());

        assertThatThrownBy(() -> service.unggah(jwt("anggota"), "a.pdf", new byte[]{1}))
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode()).isEqualTo("PENYIMPANAN_TIDAK_TERSEDIA"));
        verify(jdbc, never()).update(contains("insert into t_document"), any(Object[].class));
    }

    @Test
    void hapusHanyaRolePpDanMenghapusObjek() {
        assertThatThrownBy(() -> service.hapus(jwt("admin_pw"), 1L))
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        when(jdbc.queryForList(contains("where d.id = ?"), eq(1L))).thenReturn(List.of(dok(1, "berkas lama.pdf")));
        service.hapus(jwt("admin_pp"), 1L);

        verify(jdbc).update("delete from t_document where id = ?", 1L);
        verify(storage).deleteFile("files/berkas lama.pdf");
    }

    @Test
    void unduhMemakaiNamaTampilDanTipeKonten() {
        when(jdbc.queryForList(contains("where d.id = ?"), eq(2L))).thenReturn(List.of(dok(2, "20261224051400_Data.xlsx")));
        when(storage.downloadFile(startsWith("files/20261224051400_Data.xlsx"))).thenReturn(new byte[]{7});

        var u = service.unduh(2L);

        assertThat(u.nama()).isEqualTo("Data.xlsx");
        assertThat(u.tipe()).contains("spreadsheetml");
        assertThat(u.isi()).containsExactly(7);
    }
}

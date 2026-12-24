package id.or.persis.pemudi.annisaservice.service.berkas;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.monografi.MonografiService;
import id.or.persis.pemudi.annisaservice.service.monografi.TingkatMonografi;
import id.or.persis.pemudi.annisaservice.service.performa.PerformaService;
import id.or.persis.pemudi.annisaservice.service.performa.TingkatPerforma;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.Jwt;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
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
 * Date: 25/12/26
 * Time: 04.54
 */
@ExtendWith(MockitoExtension.class)
class FotoJamiyyahServiceTest {

    @Mock
    MonografiService monografiService;
    @Mock
    PerformaService performaService;
    @Mock
    StorageService storage;
    @InjectMocks
    FotoJamiyyahService service;

    private final Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0101").build();

    private static String kode(Throwable e) {
        return ((BusinessException) e).getErrorCode();
    }

    @Test
    void fotoMonografiDiambilDariKunciService() {
        when(monografiService.kunciFoto(any(), any(), any(Long.class))).thenReturn("images/monografi/pw/Jawa Barat_1.jpg");
        when(storage.downloadFile("images/monografi/pw/Jawa Barat_1.jpg")).thenReturn(new byte[]{9});
        BerkasS3.Unduhan u = service.monografi(jwt, TingkatMonografi.PW, 3L);
        assertThat(u.tipe()).isEqualTo("image/jpeg");
        assertThat(u.nama()).isEqualTo("Jawa Barat_1.jpg");
        assertThat(u.isi()).containsExactly(9);
    }

    @Test
    void fotoBawaanAtauBerkasHilangMenjadi404() {
        when(performaService.kunciFoto(any(), any(), any(Long.class))).thenReturn(null);
        assertThatThrownBy(() -> service.performa(jwt, TingkatPerforma.PC, 1L)).satisfies(e -> assertThat(kode(e)).isEqualTo("BERKAS_TIDAK_ADA"));
        verifyNoInteractions(storage);

        when(performaService.kunciFoto(any(), any(), any(Long.class))).thenReturn("images/performa/pc/a/b/c/x.png");
        when(storage.downloadFile("images/performa/pc/a/b/c/x.png")).thenThrow(NoSuchKeyException.builder().message("x").build());
        assertThatThrownBy(() -> service.performa(jwt, TingkatPerforma.PC, 1L)).satisfies(e -> assertThat(kode(e)).isEqualTo("BERKAS_TIDAK_ADA"));
    }

    @Test
    void unggahFotoMonografiDisimpanJpegDanFotoLamaDihapus() throws Exception {
        when(monografiService.tujuanFoto(jwt, TingkatMonografi.PD, 5L))
                .thenReturn(new TujuanFoto("images/monografi/pd/", "Kab. Bandung", "images/monografi/pd/lama.png"));
        String nama = service.unggahMonografi(jwt, TingkatMonografi.PD, 5L,
                new MockMultipartFile("file", "a.png", "image/png", FotoProfilTest.png(400, 300)));
        assertThat(nama).matches("Kab\\. Bandung_\\d{8}_\\d{6}\\.jpg");
        verify(storage).simpan(eq("images/monografi/pd/" + nama), any(), eq("image/jpeg"));
        verify(monografiService).simpanFoto(jwt, TingkatMonografi.PD, 5L, nama);
        verify(storage).deleteFile("images/monografi/pd/lama.png");
    }

    @Test
    void unggahFotoPerformaTanpaFotoLamaTidakMenghapus() throws Exception {
        when(performaService.tujuanFoto(jwt, TingkatPerforma.PC, 7L))
                .thenReturn(new TujuanFoto("images/performa/pc/Jawa Barat/Kab. Bandung/Banjaran/", "PC94", null));
        String nama = service.unggahPerforma(jwt, TingkatPerforma.PC, 7L,
                new MockMultipartFile("file", "a.jpg", "image/jpeg", FotoProfilTest.png(400, 300)));
        assertThat(nama).startsWith("PC94_");
        verify(storage).simpan(startsWith("images/performa/pc/Jawa Barat/Kab. Bandung/Banjaran/PC94_"), any(), eq("image/jpeg"));
        verify(storage, never()).deleteFile(any());
    }

    @Test
    void unggahBukanGambarAtauKosongDitolakSebelumMenyentuhData() {
        assertThatThrownBy(() -> service.unggahPerforma(jwt, TingkatPerforma.PW, 1L,
                new MockMultipartFile("file", "a.txt", "text/plain", "halo".getBytes())))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("FOTO_TIDAK_VALID"));
        assertThatThrownBy(() -> service.unggahMonografi(jwt, TingkatMonografi.PW, 1L,
                new MockMultipartFile("file", new byte[0])))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("FOTO_WAJIB"));
        verifyNoInteractions(storage, monografiService, performaService);
    }

    @Test
    void namaBerkasDibersihkan() {
        LocalDateTime w = LocalDateTime.of(2026, 12, 25, 5, 40, 1);
        assertThat(FotoJamiyyahService.namaBerkas("Jawa/Barat <x>", w)).isEqualTo("JawaBarat x_25122026_054001.jpg");
        assertThat(FotoJamiyyahService.namaBerkas(null, w)).isEqualTo("foto_25122026_054001.jpg");
    }

    @Test
    void unggahSkMonografiHanyaPdfDanSkLamaDihapus() {
        assertThatThrownBy(() -> service.unggahSkMonografi(jwt, TingkatMonografi.PC, 5L,
                new MockMultipartFile("file", "sk.pdf", "application/pdf", "bukan pdf".getBytes())))
                .satisfies(e -> assertThat(kode(e)).isEqualTo("SK_TIDAK_VALID"));
        verifyNoInteractions(storage);

        when(monografiService.tujuanSk(jwt, TingkatMonografi.PC, 5L))
                .thenReturn(new TujuanFoto("images/monografi/pc/sk/", "Cibiru", "images/monografi/pc/sk/SK_lama.pdf"));
        String nama = service.unggahSkMonografi(jwt, TingkatMonografi.PC, 5L,
                new MockMultipartFile("file", "sk.pdf", "application/pdf", "%PDF-1.4 isi".getBytes()));
        assertThat(nama).matches("SK_Cibiru_\\d{8}_\\d{6}\\.pdf");
        verify(storage).simpan(eq("images/monografi/pc/sk/" + nama), any(), eq("application/pdf"));
        verify(monografiService).simpanSk(jwt, TingkatMonografi.PC, 5L, nama);
        verify(storage).deleteFile("images/monografi/pc/sk/SK_lama.pdf");
    }

    @Test
    void unduhSkMonografi() {
        when(monografiService.kunciSk(any(), any(), any(Long.class))).thenReturn("images/monografi/pw/sk/SK_Jabar.pdf");
        when(storage.downloadFile("images/monografi/pw/sk/SK_Jabar.pdf")).thenReturn(new byte[]{1});
        BerkasS3.Unduhan u = service.skMonografi(jwt, TingkatMonografi.PW, 3L);
        assertThat(u.nama()).isEqualTo("SK_Jabar.pdf");
        assertThat(u.tipe()).isEqualTo("application/pdf");
    }
}

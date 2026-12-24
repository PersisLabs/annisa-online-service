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
import org.springframework.security.oauth2.jwt.Jwt;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
}

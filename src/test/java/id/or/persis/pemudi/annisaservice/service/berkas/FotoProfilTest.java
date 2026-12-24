package id.or.persis.pemudi.annisaservice.service.berkas;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
class FotoProfilTest {

    static byte[] png(int w, int h) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB), "png", out);
        return out.toByteArray();
    }

    @Test
    void fotoBesarDipotongTigaBanding4DanDiperkecil() throws Exception {
        BufferedImage hasil = ImageIO.read(new ByteArrayInputStream(FotoProfil.olah(png(2000, 1000))));
        assertThat(hasil.getWidth()).isEqualTo(750);
        assertThat(hasil.getHeight()).isEqualTo(1000);
        hasil = ImageIO.read(new ByteArrayInputStream(FotoProfil.dariDataUrl(
                "data:image/png;base64," + Base64.getEncoder().encodeToString(png(1800, 3000)))));
        assertThat(hasil.getWidth()).isEqualTo(900);
        assertThat(hasil.getHeight()).isEqualTo(1200);
    }

    @Test
    void fotoUnitDiperkecilTanpaDipotong() throws Exception {
        BufferedImage hasil = ImageIO.read(new ByteArrayInputStream(FotoProfil.perkecil(png(3200, 1800))));
        assertThat(hasil.getWidth()).isEqualTo(1600);
        assertThat(hasil.getHeight()).isEqualTo(900);
        hasil = ImageIO.read(new ByteArrayInputStream(FotoProfil.perkecil(png(800, 600))));
        assertThat(hasil.getWidth()).isEqualTo(800);
        assertThat(hasil.getHeight()).isEqualTo(600);
        assertThatThrownBy(() -> FotoProfil.perkecil(new byte[]{1, 2, 3})).isInstanceOf(BusinessException.class);
    }

    @Test
    void bukanGambarDitolak() {
        assertThatThrownBy(() -> FotoProfil.dariDataUrl("data:image/png;base64,aGFsbw==")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> FotoProfil.dariDataUrl("")).hasMessageContaining("wajib");
        assertThatThrownBy(() -> FotoProfil.dariDataUrl("data:image/png,xx")).hasMessageContaining("Format");
    }
}

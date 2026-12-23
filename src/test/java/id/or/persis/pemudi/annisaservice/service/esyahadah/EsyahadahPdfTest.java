package id.or.persis.pemudi.annisaservice.service.esyahadah;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;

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
class EsyahadahPdfTest {

    @Test
    void latarDiperkecilKeJpeg() throws Exception {
        BufferedImage besar = new BufferedImage(3508, 2480, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(besar, "png", png);

        BufferedImage hasil = ImageIO.read(new ByteArrayInputStream(EsyahadahPdf.perkecil(png.toByteArray(), 1754)));

        assertThat(hasil.getWidth()).isEqualTo(1754);
        assertThat(hasil.getHeight()).isEqualTo(1240);
    }

    @Test
    void teksDisaringDanDiperkecilAgarMuat() throws Exception {
        try (PDDocument doc = new PDDocument();
             InputStream in = getClass().getClassLoader().getResourceAsStream("fonts/Poppins-SemiBold.ttf")) {
            PDType0Font f = PDType0Font.load(doc, in, true);
            assertThat(EsyahadahPdf.aman(f, "  Fulanah\u4E2D  Contoh ")).isEqualTo("Fulanah Contoh");
            assertThat(EsyahadahPdf.aman(f, null)).isEmpty();
            assertThat(EsyahadahPdf.muat(f, "Nama Yang Sangat Panjang Sekali Untuk Garis", 17, 100)).isLessThan(17);
            assertThat(EsyahadahPdf.muat(f, "Ani", 17, 400)).isEqualTo(17);
        }
    }
}

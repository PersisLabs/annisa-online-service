package id.or.persis.pemudi.annisaservice.service.muktamar13;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 09.58
 */
class NameTagMuktamar13PdfTest {

    @Test
    void duaHalamanPerOrangDenganNamaNpaBagianDanKode() throws IOException {
        var dengan = new NameTagMuktamar13Pdf.Kartu(NameTagMuktamar13Pdf.Jenis.PANITIA, "PTABC234", "Rina Contoh", "25.0099", "PERSIS Labs",
                PanitiaMuktamar13ServiceTest.png(300, 300), "https://contoh.test/muktamar13/checkin/PTABC234");
        var tanpa = new NameTagMuktamar13Pdf.Kartu(NameTagMuktamar13Pdf.Jenis.PESERTA, "PSXYZ789", "Nur Contoh", null, null, null,
                "https://contoh.test/muktamar13/checkin/PSXYZ789");
        try (PDDocument doc = Loader.loadPDF(NameTagMuktamar13Pdf.buat(List.of(dengan, tanpa)))) {
            assertThat(doc.getNumberOfPages()).isEqualTo(4);
            assertThat(doc.getPage(0).getMediaBox().getWidth()).isEqualTo(141.75f);
            assertThat(doc.getPage(0).getMediaBox().getHeight()).isEqualTo(240.75f);
            PDFTextStripper t = new PDFTextStripper();
            t.setStartPage(1);
            t.setEndPage(2);
            String satu = t.getText(doc).replace("P T A B C 2 3 4", "PTABC234");
            assertThat(satu).contains("RINA CONTOH", "NPA:25.0099", "PERSIS LABS", "PTABC234");
            t.setStartPage(3);
            t.setEndPage(3);
            assertThat(t.getText(doc)).contains("NC", "NUR CONTOH").doesNotContain("NPA:");
        }
    }

    @Test
    void namaPanjangDisingkatDariTengah() throws IOException {
        try (PDDocument doc = new PDDocument(); InputStream in = getClass().getClassLoader().getResourceAsStream("fonts/Poppins-Bold.ttf")) {
            PDType0Font f = PDType0Font.load(doc, in);
            String[] pendek = NameTagMuktamar13Pdf.namaTag(f, "Siti Aminah");
            assertThat(pendek).containsExactly("SITI AMINAH", "9.5");
            String[] panjang = NameTagMuktamar13Pdf.namaTag(f, "Siti Nurhaliza Rahmawati Kusumaningrum Fatimah Azzahra");
            assertThat(panjang[0]).startsWith("SITI ").endsWith(" AZZAHRA").contains(".");
            assertThat(Float.parseFloat(panjang[1])).isBetween(7f, 9.5f);
        }
        assertThat(NameTagMuktamar13Pdf.inisial("rina contoh lestari")).isEqualTo("RC");
    }
}

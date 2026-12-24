package id.or.persis.pemudi.annisaservice.service.esyahadah;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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

/**
 * Menggambar e-Syahadah A4 landscape di atas gambar latar resmi. Latar (berisi tanda tangan pimpinan) tidak
 * disimpan di repo: diambil dari folder statis yang dapat dibaca publik, diperkecil ke ±150 dpi, lalu di-cache.
 * Posisi teks diukur dari gambar latar (842 × 595 pt).
 */
@Slf4j
@Component
public class EsyahadahPdf {

    /** Isi satu lembar. tempat/tanggal sudah berupa teks tampilan; nilai hanya untuk PKP. */
    public record Lembar(JenisSyahadah jenis, String nomor, String nama, String pc, String tempat, String tanggal,
                        List<String> nilai, byte[] foto) {
    }

    private static final float LEBAR = PDRectangle.A4.getHeight();
    private static final float TINGGI = PDRectangle.A4.getWidth();
    private static final Color WARNA = new Color(68, 67, 67);

    private final String latarUrl;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    private final Map<String, byte[]> cache = new ConcurrentHashMap<>();

    public EsyahadahPdf(@Value("${annisa.esyahadah.latar-url:https://annisa-online.s3.ap-southeast-1.amazonaws.com/static/}") String latarUrl) {
        this.latarUrl = latarUrl.endsWith("/") ? latarUrl : latarUrl + "/";
    }

    public byte[] buat(Lembar l) {
        byte[] latar = statis(l.jenis().latar, true);
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(new PDRectangle(LEBAR, TINGGI));
            doc.addPage(page);
            PDType0Font medium = font(doc, "fonts/Poppins-Medium.ttf");
            PDType0Font tebal = font(doc, "fonts/Poppins-SemiBold.ttf");
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.drawImage(JPEGFactory.createFromByteArray(doc, latar), 0, 0, LEBAR, TINGGI);
                cs.setNonStrokingColor(WARNA);
                if (l.jenis().pelatihan()) {
                    pkp(doc, cs, l, medium, tebal);
                } else {
                    maruf(doc, cs, l, medium, tebal);
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            log.error("Gagal membuat PDF e-Syahadah {}: {}", l.jenis(), e.getMessage());
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "ESYAHADAH_GAGAL", "e-Syahadah gagal dibuat.");
        }
    }

    private void maruf(PDDocument doc, PDPageContentStream cs, Lembar l, PDType0Font medium, PDType0Font tebal) throws IOException {
        boolean pra = l.jenis() == JenisSyahadah.PRAMARUF;
        tengah(cs, tebal, l.nama(), 421.0f, 339.2f, 17, 400);
        tengah(cs, medium, l.tempat(), pra ? 592.9f : 581.0f, 276.0f, 11, 150);
        tengah(cs, medium, l.pc(), 324.5f, 261.3f, 11, 118);
        tengah(cs, medium, l.tanggal(), 542.7f, 261.3f, 11, 145);
        if (l.nomor() != null) {
            kiri(cs, medium, "No. " + l.nomor(), 42f, 366f, 7.5f, 200);
        }
        foto(doc, cs, l.foto(), 651.2f, 316.0f, 84.9f, 113.0f);
    }

    private void pkp(PDDocument doc, PDPageContentStream cs, Lembar l, PDType0Font medium, PDType0Font tebal) throws IOException {
        tengah(cs, tebal, l.nama(), 297.5f, 335.7f, 17, 330);
        tengah(cs, medium, l.tempat(), 193.0f, 254.3f, 11, 115);
        tengah(cs, medium, l.tanggal(), 411.2f, 254.3f, 11, 145);
        // PKP: 3 baris nilai sesuai latar resmi. TAM: 4 baris dengan jarak yang sama; sesuaikan bila desain latar
        // TAM resmi (ESyahadah_TAM.jpg) memakai posisi lain.
        float[] baris = l.jenis() == JenisSyahadah.TAM
                ? new float[]{298.5f, 275.3f, 250.8f, 226.6f}
                : new float[]{298.5f, 275.3f, 250.8f};
        List<String> nilai = l.nilai() == null ? List.of() : l.nilai();
        for (int i = 0; i < baris.length && i < nilai.size(); i++) {
            tengah(cs, tebal, nilai.get(i), 799.2f, baris[i], 12, 40);
        }
        foto(doc, cs, l.foto(), 675.7f, 426.2f, 85.6f, 113.7f);
    }

    // ------------------------------------------------------------------ gambar & teks

    private void foto(PDDocument doc, PDPageContentStream cs, byte[] isi, float x, float y, float w, float h) throws IOException {
        byte[] foto = isi;
        if (foto == null || foto.length == 0) {
            foto = statis("default.png", false);
        }
        PDImageXObject img;
        try {
            img = PDImageXObject.createFromByteArray(doc, foto, "foto");
        } catch (IOException | IllegalArgumentException e) {
            log.warn("Foto e-Syahadah tidak terbaca, memakai foto default: {}", e.getMessage());
            img = PDImageXObject.createFromByteArray(doc, statis("default.png", false), "foto");
        }
        // object-fit: cover di dalam kotak foto latar.
        float skala = Math.max(w / img.getWidth(), h / img.getHeight());
        float iw = img.getWidth() * skala;
        float ih = img.getHeight() * skala;
        cs.saveGraphicsState();
        cs.addRect(x, y, w, h);
        cs.clip();
        cs.drawImage(img, x + (w - iw) / 2, y + (h - ih) / 2, iw, ih);
        cs.restoreGraphicsState();
    }

    private static void tengah(PDPageContentStream cs, PDType0Font f, String teks, float cx, float y, float ukuran, float maks)
            throws IOException {
        String t = aman(f, teks);
        if (t.isEmpty()) {
            return;
        }
        float u = muat(f, t, ukuran, maks);
        tulis(cs, f, t, cx - lebar(f, t, u) / 2, y, u);
    }

    private static void kiri(PDPageContentStream cs, PDType0Font f, String teks, float x, float y, float ukuran, float maks)
            throws IOException {
        String t = aman(f, teks);
        if (!t.isEmpty()) {
            tulis(cs, f, t, x, y, muat(f, t, ukuran, maks));
        }
    }

    private static void tulis(PDPageContentStream cs, PDType0Font f, String t, float x, float y, float u) throws IOException {
        cs.beginText();
        cs.setFont(f, u);
        cs.newLineAtOffset(x, y);
        cs.showText(t);
        cs.endText();
    }

    /** Perkecil huruf sampai teks muat (minimal 7 pt). */
    static float muat(PDType0Font f, String t, float ukuran, float maks) throws IOException {
        float u = ukuran;
        while (u > 7 && lebar(f, t, u) > maks) {
            u -= 0.5f;
        }
        return u;
    }

    private static float lebar(PDType0Font f, String t, float u) throws IOException {
        return f.getStringWidth(t) / 1000 * u;
    }

    /** Buang karakter yang tidak ada di font (mis. aksara selain Latin) agar PDF tetap terbentuk. */
    static String aman(PDType0Font f, String teks) {
        if (teks == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        teks.strip().codePoints().forEach(cp -> {
            String c = new String(Character.toChars(cp));
            try {
                f.encode(c);
                sb.append(c);
            } catch (IOException | IllegalArgumentException e) {
                sb.append(' ');
            }
        });
        return sb.toString().replaceAll("\\s+", " ").strip();
    }

    private static PDType0Font font(PDDocument doc, String path) throws IOException {
        try (InputStream in = EsyahadahPdf.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("Font " + path + " tidak ada");
            }
            return PDType0Font.load(doc, in, true);
        }
    }

    // ------------------------------------------------------------------ aset statis

    /** Ambil aset dari folder statis (di-cache). Latar diperkecil & dikonversi ke JPEG agar PDF ringan. */
    byte[] statis(String nama, boolean latar) {
        return cache.computeIfAbsent(nama, n -> {
            try {
                HttpResponse<byte[]> r = http.send(HttpRequest.newBuilder(URI.create(latarUrl + n))
                        .timeout(Duration.ofSeconds(30)).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
                if (latar && (r.statusCode() == 403 || r.statusCode() == 404)) {
                    log.warn("Latar e-Syahadah {} belum ada di folder statis", n);
                    throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "LATAR_BELUM_ADA",
                            "Desain e-Syahadah ini belum tersedia. Hubungi admin PP untuk mengunggah templatnya.");
                }
                if (r.statusCode() != 200) {
                    throw new IOException("HTTP " + r.statusCode());
                }
                return latar ? perkecil(r.body(), 1754) : r.body();
            } catch (IOException | InterruptedException e) {
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                log.error("Aset e-Syahadah {} gagal diambil: {}", n, e.getMessage());
                throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "LATAR_TIDAK_TERSEDIA",
                        "Templat e-Syahadah sedang tidak dapat diambil. Coba lagi nanti.");
            }
        });
    }

    static byte[] perkecil(byte[] asli, int lebarMaks) throws IOException {
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(asli));
        if (src == null) {
            throw new IOException("Gambar latar tidak terbaca");
        }
        int w = Math.min(lebarMaks, src.getWidth());
        int h = Math.round(src.getHeight() * (w / (float) src.getWidth()));
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, Color.WHITE, null);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam p = writer.getDefaultWriteParam();
        p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        p.setCompressionQuality(0.88f);
        try (MemoryCacheImageOutputStream ios = new MemoryCacheImageOutputStream(out)) {
            writer.setOutput(ios);
            writer.write(null, new IIOImage(dst, null, null), p);
        } finally {
            writer.dispose();
        }
        return out.toByteArray();
    }
}

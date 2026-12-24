package id.or.persis.pemudi.annisaservice.service.acara;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Component;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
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
import java.util.Locale;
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
 * Time: 07.15
 */

/**
 * E-syahadah acara (port EsyahadahSeminar): templat 4500 px diunduh sekali dari URL konfigurasi, diperkecil ke
 * A4 300 dpi, lalu nama peserta ditulis di kotak nama (kotak & warna diukur dari templat seminar lama).
 */
@Slf4j
@Component
public class EsyahadahAcaraPdf {

    private static final float ASLI = 4500f;
    private static final float KOTAK_KIRI = 1185;
    private static final float KOTAK_KANAN = 3406;
    private static final float KOTAK_TENGAH_Y = 1357;
    private static final float JARAK_TEPI = 110;
    /** Ukuran GD (poin @96 dpi) aplikasi lama: 120 → 56 pada gambar 4500 px. */
    private static final float UKURAN_MAKS = 120 * 96f / 72f;
    private static final float UKURAN_MIN = 56 * 96f / 72f;
    private static final Color WARNA = new Color(0xD0, 0x06, 0x80);
    private static final int LEBAR_KELUARAN = 3508;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    private final Map<String, byte[]> cache = new ConcurrentHashMap<>();

    public byte[] buat(String urlTemplat, String nama) {
        if (urlTemplat == null || urlTemplat.isBlank()) {
            throw new IllegalStateException("Templat e-syahadah belum dikonfigurasi.");
        }
        byte[] latar = templat(urlTemplat);
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDRectangle a4 = new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
            PDPage page = new PDPage(a4);
            doc.addPage(page);
            PDImageXObject img = PDImageXObject.createFromByteArray(doc, latar, "templat");
            PDType0Font font;
            try (InputStream in = getClass().getClassLoader().getResourceAsStream("fonts/Poppins-SemiBold.ttf")) {
                if (in == null) {
                    throw new IOException("Font Poppins-SemiBold tidak ada");
                }
                font = PDType0Font.load(doc, in, true);
            }
            float w = a4.getWidth();
            float h = a4.getHeight();
            float s = w / ASLI;
            String teks = ETiketPdf.aman(font, rapikanNama(nama));
            float kiri = KOTAK_KIRI * s;
            float kanan = KOTAK_KANAN * s;
            float maks = kanan - kiri - 2 * JARAK_TEPI * s;
            float ukuran = UKURAN_MAKS * s;
            while (ukuran > UKURAN_MIN * s && lebar(font, teks, ukuran) > maks) {
                ukuran -= 0.25f;
            }
            float kapital = font.getFontDescriptor().getCapHeight() / 1000 * ukuran;
            float tengahY = h - KOTAK_TENGAH_Y * (h / (ASLI * img.getHeight() / img.getWidth()));
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.drawImage(img, 0, 0, w, h);
                cs.beginText();
                cs.setNonStrokingColor(WARNA);
                cs.setFont(font, ukuran);
                cs.newLineAtOffset((kiri + kanan - lebar(font, teks, ukuran)) / 2, tengahY - kapital / 2);
                cs.showText(teks);
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("E-syahadah gagal dibuat: " + e.getMessage(), e);
        }
    }

    /** Huruf kapital semua / kecil semua dijadikan Title Case; spasi berlebih dirapikan. */
    public static String rapikanNama(String nama) {
        String n = nama == null ? "" : nama.strip().replaceAll("\\s+", " ");
        if (n.equals(n.toLowerCase(Locale.ROOT)) || n.equals(n.toUpperCase(Locale.ROOT))) {
            StringBuilder sb = new StringBuilder();
            boolean awal = true;
            for (char c : n.toLowerCase(Locale.ROOT).toCharArray()) {
                sb.append(awal ? Character.toTitleCase(c) : c);
                awal = !Character.isLetterOrDigit(c) && c != '\'';
            }
            return sb.toString();
        }
        return n;
    }

    private static float lebar(PDType0Font f, String t, float u) throws IOException {
        return f.getStringWidth(t) / 1000 * u;
    }

    byte[] templat(String url) {
        return cache.computeIfAbsent(url, u -> {
            try {
                HttpResponse<byte[]> r = http.send(HttpRequest.newBuilder(URI.create(u)).timeout(Duration.ofSeconds(60)).GET().build(),
                        HttpResponse.BodyHandlers.ofByteArray());
                if (r.statusCode() != 200) {
                    throw new IOException("HTTP " + r.statusCode());
                }
                return perkecil(r.body());
            } catch (IOException | InterruptedException e) {
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                log.error("Templat e-syahadah {} gagal diunduh: {}", u, e.getMessage());
                throw new IllegalStateException("Templat e-syahadah tidak dapat diunduh.", e);
            }
        });
    }

    /** PNG 4500 px (~3,6 MB) → JPEG A4 300 dpi agar PDF & email tetap ringan. */
    static byte[] perkecil(byte[] asli) throws IOException {
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(asli));
        if (src == null) {
            throw new IOException("Templat bukan gambar");
        }
        int tinggi = Math.round(src.getHeight() * (float) LEBAR_KELUARAN / src.getWidth());
        BufferedImage dst = new BufferedImage(LEBAR_KELUARAN, tinggi, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, LEBAR_KELUARAN, tinggi);
        g.drawImage(src, 0, 0, LEBAR_KELUARAN, tinggi, null);
        g.dispose();
        ImageWriter w = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam p = w.getDefaultWriteParam();
        p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        p.setCompressionQuality(0.88f);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
            w.setOutput(ios);
            w.write(null, new IIOImage(dst, null, null), p);
        } finally {
            w.dispose();
        }
        return out.toByteArray();
    }
}

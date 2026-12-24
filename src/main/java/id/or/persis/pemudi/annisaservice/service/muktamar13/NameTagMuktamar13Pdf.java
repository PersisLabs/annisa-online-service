package id.or.persis.pemudi.annisaservice.service.muktamar13;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import id.or.persis.pemudi.annisaservice.service.acara.ETiketPdf;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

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

/**
 * Name tag Muktamar XIII (port _kartu_peserta.blade.php): 50 × 84,93 mm, tiap orang dua halaman (depan lalu belakang)
 * supaya bisa dicetak bolak-balik. Latar desain resmi 591 × 1004 px; koordinat di bawah dalam mm dari kiri-atas.
 */
public final class NameTagMuktamar13Pdf {

    /** Jenis kartu menentukan latar depan (tulisan PANITIA / PENINJAU / polos untuk peserta). */
    public enum Jenis { PESERTA, PENINJAU, PANITIA }

    /** foto: isi berkas mentah (JPG/PNG) atau null (diganti inisial). bagian hanya untuk panitia. */
    public record Kartu(Jenis jenis, String kode, String nama, String npa, String bagian, byte[] foto, String urlCheckin) {
    }

    /** Jumlah kartu maksimal dalam satu PDF; lebih dari itu dipecah ke ZIP oleh pemanggil. */
    public static final int PER_PDF = 25;

    private static final float MM = 72f / 25.4f;
    private static final float W = 141.75f;
    private static final float H = 240.75f;
    private static final float LEBAR_NAMA_PT = 100f;
    private static final float NAMA_MAKS = 9.5f;
    private static final float NAMA_MIN = 7f;
    private static final Color PUTIH = Color.WHITE;
    private static final Color MERAH_MUDA = new Color(0xC2, 0x18, 0x5B);
    private static final Color LATAR = new Color(0xFB, 0xE3, 0xEE);
    // Bingkai lengkung foto: x 108–509, y 212–746 px.
    private static final float FOTO_X = 9.14f;
    private static final float FOTO_Y = 17.94f;
    private static final float FOTO_W = 33.93f;
    private static final float FOTO_H = 45.18f;

    private NameTagMuktamar13Pdf() {
    }

    public static byte[] buat(List<Kartu> daftar) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType0Font tebal = font(doc, "fonts/Poppins-Bold.ttf");
            PDType0Font semi = font(doc, "fonts/Poppins-SemiBold.ttf");
            Map<Jenis, PDImageXObject> depan = Map.of(
                    Jenis.PESERTA, gambar(doc, "muktamar13/front-polos.png"),
                    Jenis.PENINJAU, gambar(doc, "muktamar13/front-polos-peninjau.png"),
                    Jenis.PANITIA, gambar(doc, "muktamar13/front-polos-panitia.png"));
            PDImageXObject belakang = gambar(doc, "muktamar13/back.png");
            for (Kartu k : daftar) {
                sisiDepan(doc, k, depan.get(k.jenis()), tebal, semi);
                sisiBelakang(doc, k, belakang, tebal);
            }
            doc.save(out);
            return out.toByteArray();
        } catch (IOException | WriterException e) {
            throw new IllegalStateException("Name tag gagal dibuat: " + e.getMessage(), e);
        }
    }

    /** Sampai PER_PDF kartu satu PDF ({dasar}.pdf), lebih dari itu ZIP berisi PDF per PER_PDF kartu ({dasar}.zip). */
    public static BerkasS3.Unduhan paket(List<Kartu> semua, String dasar) {
        if (semua.size() <= PER_PDF) {
            return new BerkasS3.Unduhan(dasar + ".pdf", "application/pdf", buat(semua));
        }
        int lebar = String.valueOf(semua.size()).length();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream(); ZipOutputStream zip = new ZipOutputStream(out)) {
            for (int dari = 0; dari < semua.size(); dari += PER_PDF) {
                List<Kartu> kelompok = semua.subList(dari, Math.min(semua.size(), dari + PER_PDF));
                zip.putNextEntry(new ZipEntry("name-tag-" + nol(dari + 1, lebar) + "-" + nol(dari + kelompok.size(), lebar) + ".pdf"));
                zip.write(buat(kelompok));
                zip.closeEntry();
            }
            zip.finish();
            return new BerkasS3.Unduhan(dasar + ".zip", "application/zip", out.toByteArray());
        } catch (IOException e) {
            throw new IllegalStateException("Name tag gagal dibuat: " + e.getMessage(), e);
        }
    }

    private static String nol(int n, int lebar) {
        return String.format("%0" + lebar + "d", n);
    }

    /** Ukuran asli foto bila terlalu kecil untuk dicetak jelas (perlu diperbesar lebih dari 1,5×), selain itu null. */
    public static int[] fotoTerlaluKecil(byte[] isi) {
        if (isi == null || isi.length == 0) {
            return null;
        }
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(isi));
            if (img == null || img.getWidth() == 0 || img.getHeight() == 0) {
                return null;
            }
            double perbesar = Math.max(401.0 / img.getWidth(), 534.0 / img.getHeight());
            return perbesar > 1.5 ? new int[]{img.getWidth(), img.getHeight()} : null;
        } catch (IOException e) {
            return null;
        }
    }

    private static void sisiDepan(PDDocument doc, Kartu k, PDImageXObject latar, PDType0Font tebal, PDType0Font semi) throws IOException {
        PDPage page = new PDPage(new PDRectangle(W, H));
        doc.addPage(page);
        try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
            cs.drawImage(latar, 0, 0, W, H);
            BufferedImage foto = fotoBingkai(k.foto());
            if (foto != null) {
                float x = FOTO_X * MM;
                float w = FOTO_W * MM;
                float atas = H - FOTO_Y * MM;
                float bawah = H - (FOTO_Y + FOTO_H) * MM;
                float r = w / 2;
                float cy = atas - r;
                float c = 0.5523f * r;
                cs.saveGraphicsState();
                cs.moveTo(x, cy);
                cs.curveTo(x, cy + c, x + r - c, atas, x + r, atas);
                cs.curveTo(x + r + c, atas, x + w, cy + c, x + w, cy);
                cs.lineTo(x + w, bawah);
                cs.lineTo(x, bawah);
                cs.closePath();
                cs.clip();
                cs.drawImage(JPEGFactory.createFromImage(doc, foto, 0.9f), x, bawah, w, atas - bawah);
                cs.restoreGraphicsState();
            } else {
                // Inisial 30pt di tengah bingkai (top 32 mm, line-height 1).
                tengah(cs, tebal, inisial(k.nama()), FOTO_X * MM, FOTO_W * MM, baseline(32f, 30f, 1f), 30f, PUTIH, 0);
            }
            String[] nama = namaTag(tebal, k.nama());
            float ukuran = Float.parseFloat(nama[1]);
            float topNama = 63.37f + 1.4f * 0.3528f * (NAMA_MAKS - ukuran) / 2;
            tengah(cs, tebal, nama[0], 0, W, baseline(topNama, ukuran, 1.4f), ukuran, PUTIH, 0);
            if (ada(k.npa())) {
                tengah(cs, semi, "NPA:" + k.npa(), 0, W, baseline(66.95f, 6.3f, 1.4f), 6.3f, PUTIH, 0);
            }
            if (ada(k.bagian())) {
                tengah(cs, tebal, k.bagian().toUpperCase(Locale.ROOT), 2 * MM, 46 * MM, baseline(71.6f, 6.5f, 1.4f), 6.5f, MERAH_MUDA, 0.3f);
            }
        }
    }

    private static void sisiBelakang(PDDocument doc, Kartu k, PDImageXObject latar, PDType0Font tebal) throws IOException, WriterException {
        PDPage page = new PDPage(new PDRectangle(W, H));
        doc.addPage(page);
        try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
            cs.drawImage(latar, 0, 0, W, H);
            // Kotak putih di atas kotak pink (x 128–462, y 151–487 px).
            kotakBulat(cs, 11.93f * MM, H - (13.87f + 26.06f) * MM, 26.06f * MM, 26.06f * MM, 2.2f * MM);
            BitMatrix m = new QRCodeWriter().encode(k.urlCheckin(), BarcodeFormat.QR_CODE, 0, 0,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H, EncodeHintType.MARGIN, 0));
            float sisi = 22.17f * MM;
            float x0 = 13.87f * MM;
            float y0 = H - 14.3f * MM;
            float modul = sisi / m.getWidth();
            cs.setNonStrokingColor(Color.BLACK);
            for (int y = 0; y < m.getHeight(); y++) {
                for (int x = 0; x < m.getWidth(); x++) {
                    if (m.get(x, y)) {
                        cs.addRect(x0 + x * modul, y0 - (y + 1) * modul, modul + 0.02f, modul + 0.02f);
                    }
                }
            }
            cs.fill();
            tengah(cs, tebal, k.kode(), 11.93f * MM, 26.06f * MM, H - 38.45f * MM, 6f, MERAH_MUDA, 1f);
        }
    }

    /** Baseline (pt dari bawah) untuk teks yang kotaknya mulai di top mm (Poppins: ascent 1,05, descent 0,35). */
    private static float baseline(float topMm, float ukuran, float lineHeight) {
        float setengahSela = (lineHeight - 1.4f) / 2 * ukuran;
        return H - topMm * MM - setengahSela - 1.05f * ukuran;
    }

    private static void tengah(PDPageContentStream cs, PDType0Font f, String teks, float x, float lebar, float y, float u, Color c,
                               float spasi) throws IOException {
        String t = ETiketPdf.aman(f, teks);
        if (t.isEmpty()) {
            return;
        }
        float w = f.getStringWidth(t) / 1000 * u + spasi * (t.codePointCount(0, t.length()) - 1);
        cs.beginText();
        cs.setNonStrokingColor(c);
        cs.setFont(f, u);
        cs.setCharacterSpacing(spasi);
        cs.newLineAtOffset(x + (lebar - w) / 2, y);
        cs.showText(t);
        cs.endText();
        cs.setCharacterSpacing(0);
    }

    private static void kotakBulat(PDPageContentStream cs, float x, float y, float w, float h, float r) throws IOException {
        float c = 0.5523f * r;
        cs.setNonStrokingColor(PUTIH);
        cs.moveTo(x + r, y);
        cs.lineTo(x + w - r, y);
        cs.curveTo(x + w - r + c, y, x + w, y + r - c, x + w, y + r);
        cs.lineTo(x + w, y + h - r);
        cs.curveTo(x + w, y + h - r + c, x + w - r + c, y + h, x + w - r, y + h);
        cs.lineTo(x + r, y + h);
        cs.curveTo(x + r - c, y + h, x, y + h - r + c, x, y + h - r);
        cs.lineTo(x, y + r);
        cs.curveTo(x, y + r - c, x + r - c, y, x + r, y);
        cs.closePath();
        cs.fill();
    }

    /**
     * Nama satu baris sebesar mungkin (9,5–7 pt) dalam lebar pita; bila masih kepanjangan, nama tengah disingkat
     * jadi inisial dari belakang (namaTag aplikasi lama). Hasil: [teks, ukuran].
     */
    static String[] namaTag(PDType0Font f, String nama) throws IOException {
        List<String> kata = new ArrayList<>(Arrays.asList(ETiketPdf.aman(f, nama == null ? "" : nama.toUpperCase(Locale.ROOT)).split(" ")));
        kata.removeIf(String::isEmpty);
        for (int singkat = kata.size() - 2; ; singkat--) {
            String teks = String.join(" ", kata);
            for (float u = NAMA_MAKS; u >= NAMA_MIN; u -= 0.25f) {
                if (f.getStringWidth(teks) / 1000 * u <= LEBAR_NAMA_PT) {
                    return new String[]{teks, Float.toString(u)};
                }
            }
            if (singkat < 1) {
                return new String[]{teks, Float.toString(NAMA_MIN)};
            }
            kata.set(singkat, kata.get(singkat).substring(0, 1) + ".");
        }
    }

    /** Dua huruf awal nama untuk pengganti foto. */
    static String inisial(String nama) {
        StringBuilder sb = new StringBuilder();
        for (String k : (nama == null ? "" : nama.strip()).split("\\s+")) {
            if (!k.isEmpty() && sb.length() < 2) {
                sb.appendCodePoint(k.codePointAt(0));
            }
        }
        return sb.toString().toUpperCase(Locale.ROOT);
    }

    /** Foto dipotong (object-fit: cover) ke rasio bingkai, 401 × 534 px; null bila tak terbaca. */
    static BufferedImage fotoBingkai(byte[] isi) {
        if (isi == null || isi.length == 0) {
            return null;
        }
        BufferedImage src;
        try {
            src = ImageIO.read(new ByteArrayInputStream(isi));
        } catch (IOException e) {
            return null;
        }
        if (src == null) {
            return null;
        }
        int tw = 401;
        int th = 534;
        double skala = Math.max((double) tw / src.getWidth(), (double) th / src.getHeight());
        int cw = (int) Math.round(tw / skala);
        int ch = (int) Math.round(th / skala);
        int x = Math.max(0, (src.getWidth() - cw) / 2);
        int y = Math.max(0, (src.getHeight() - ch) / 2);
        BufferedImage dst = new BufferedImage(tw, th, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(src, 0, 0, tw, th, x, y, x + cw, y + ch, LATAR, null);
        g.dispose();
        return dst;
    }

    private static PDImageXObject gambar(PDDocument doc, String path) throws IOException {
        try (InputStream in = NameTagMuktamar13Pdf.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("Gambar " + path + " tidak ada");
            }
            return PDImageXObject.createFromByteArray(doc, in.readAllBytes(), path);
        }
    }

    private static PDType0Font font(PDDocument doc, String path) throws IOException {
        try (InputStream in = NameTagMuktamar13Pdf.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("Font " + path + " tidak ada");
            }
            return PDType0Font.load(doc, in, true);
        }
    }

    private static boolean ada(String s) {
        return s != null && !s.isBlank();
    }
}

package id.or.persis.pemudi.annisaservice.service.acara;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.05
 */

/** E-tiket acara (A5 tegak) dengan QR check-in, dibuat saat diminta. */
public final class ETiketPdf {

    private static final float W = PDRectangle.A5.getWidth();
    private static final float H = PDRectangle.A5.getHeight();
    private static final float M = 32;
    private static final Color AKSEN = new Color(219, 39, 119);
    private static final Color TEKS = new Color(51, 51, 51);
    private static final Color REDUP = new Color(115, 115, 115);

    private ETiketPdf() {
    }

    public static byte[] buat(AcaraProperties.Info info, Peserta p, String urlCheckin) {
        return buat(info, p, urlCheckin, "Nomor Registrasi", List.of(), List.of());
    }

    /**
     * @param labelNomor label di atas nomor registrasi (funwalk: "Nomor Registrasi / Doorprize")
     * @param tambahan   baris data peserta tambahan, mis. {"Ketua Regu", "..."}
     * @param catatan    baris keterangan di bawah info acara
     */
    public static byte[] buat(AcaraProperties.Info info, Peserta p, String urlCheckin, String labelNomor, List<String[]> tambahan,
                              List<String> catatan) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A5);
            doc.addPage(page);
            PDType0Font biasa = font(doc, "fonts/Poppins-Medium.ttf");
            PDType0Font tebal = font(doc, "fonts/Poppins-SemiBold.ttf");
            PDImageXObject qr = LosslessFactory.createFromImage(doc, qr(urlCheckin, 400));
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.setNonStrokingColor(AKSEN);
                cs.addRect(0, H - 118, W, 118);
                cs.fill();
                float y = H - 36;
                tulis(cs, biasa, "E-TIKET · MUKTAMAR XIII PEMUDI PERSIS", M, y, 8, Color.WHITE);
                y -= 22;
                for (String b : baris(tebal, info.getJudul(), 16, W - 2 * M)) {
                    tulis(cs, tebal, b, M, y, 16, Color.WHITE);
                    y -= 20;
                }
                for (String b : baris(biasa, info.getTema(), 8.5f, W - 2 * M)) {
                    tulis(cs, biasa, b, M, y, 8.5f, Color.WHITE);
                    y -= 11;
                }

                List<String[]> data = new ArrayList<>();
                data.add(new String[]{"Nama Lengkap", p.nama()});
                data.add(new String[]{"Status", Peserta.labelStatusAnggota(p.statusAnggota())});
                if (p.anggota() && p.npa() != null) {
                    data.add(new String[]{"NPA", p.npa()});
                }
                if (p.namaPc() != null && !p.namaPc().isBlank()) {
                    data.add(new String[]{"PC", p.namaPc()});
                }
                data.addAll(tambahan);
                List<String> keterangan = new ArrayList<>();
                for (String b : new String[]{info.getPengisi(), info.getWaktu(), info.getTempat().isBlank() ? "" : "Lokasi: " + info.getTempat()}) {
                    if (!b.isBlank()) {
                        keterangan.add(b);
                    }
                }
                keterangan.addAll(catatan);

                y = H - 150;
                tengah(cs, biasa, labelNomor, y, 9, REDUP);
                tengah(cs, tebal, p.registrationId(), y - 30, 28, TEKS);
                // QR mengecil bila data & keterangan panjang, supaya baris terakhir tidak menimpa catatan kaki (baseline >= 60).
                float sisi = Math.max(100, Math.min(150, y - 110 - 17 * data.size() - 32 - 12 * (keterangan.size() - 1) - 60));
                cs.drawImage(qr, (W - sisi) / 2, y - 60 - sisi, sisi, sisi);
                tengah(cs, biasa, "Scan QR Code untuk check-in", y - 74 - sisi, 8, REDUP);

                y = y - 110 - sisi;
                for (String[] d : data) {
                    tulis(cs, biasa, d[0], M, y, 8.5f, REDUP);
                    tulis(cs, tebal, potong(tebal, d[1], 10, W - 2 * M - 90), M + 90, y, 10, TEKS);
                    y -= 17;
                }

                y -= 8;
                cs.setStrokingColor(new Color(229, 229, 229));
                cs.moveTo(M, y + 6);
                cs.lineTo(W - M, y + 6);
                cs.stroke();
                y -= 10;
                tulis(cs, tebal, info.getJudul(), M, y, 10, AKSEN);
                y -= 14;
                for (String b : keterangan) {
                    tulis(cs, biasa, potong(biasa, b, 8.5f, W - 2 * M), M, y, 8.5f, TEKS);
                    y -= 12;
                }

                tengah(cs, biasa, "Tunjukkan e-tiket ini (cetak/digital) saat check-in.", 46, 8, REDUP);
                tengah(cs, tebal, "Admin PP Pemudi PERSIS", 32, 8.5f, TEKS);
            }
            doc.save(out);
            return out.toByteArray();
        } catch (IOException | WriterException e) {
            throw new IllegalStateException("E-tiket gagal dibuat: " + e.getMessage(), e);
        }
    }

    static BufferedImage qr(String isi, int ukuran) throws WriterException {
        BitMatrix m = new QRCodeWriter().encode(isi, BarcodeFormat.QR_CODE, ukuran, ukuran,
                Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H, EncodeHintType.MARGIN, 1));
        BufferedImage img = new BufferedImage(m.getWidth(), m.getHeight(), BufferedImage.TYPE_BYTE_BINARY);
        for (int x = 0; x < m.getWidth(); x++) {
            for (int y = 0; y < m.getHeight(); y++) {
                img.setRGB(x, y, m.get(x, y) ? 0x000000 : 0xFFFFFF);
            }
        }
        return img;
    }

    private static List<String> baris(PDType0Font f, String teks, float u, float maks) throws IOException {
        List<String> out = new ArrayList<>();
        StringBuilder b = new StringBuilder();
        for (String kata : aman(f, teks).split(" ")) {
            String coba = b.isEmpty() ? kata : b + " " + kata;
            if (lebar(f, coba, u) > maks && !b.isEmpty()) {
                out.add(b.toString());
                b = new StringBuilder(kata);
            } else {
                b = new StringBuilder(coba);
            }
        }
        if (!b.isEmpty()) {
            out.add(b.toString());
        }
        return out.size() > 3 ? out.subList(0, 3) : out;
    }

    private static String potong(PDType0Font f, String teks, float u, float maks) throws IOException {
        String t = aman(f, teks);
        if (lebar(f, t, u) <= maks) {
            return t;
        }
        while (!t.isEmpty() && lebar(f, t + "…", u) > maks) {
            t = t.substring(0, t.length() - 1);
        }
        return t.strip() + "…";
    }

    private static void tengah(PDPageContentStream cs, PDType0Font f, String t, float y, float u, Color c) throws IOException {
        String a = aman(f, t);
        tulisMentah(cs, f, a, (W - lebar(f, a, u)) / 2, y, u, c);
    }

    private static void tulis(PDPageContentStream cs, PDType0Font f, String t, float x, float y, float u, Color c) throws IOException {
        tulisMentah(cs, f, aman(f, t), x, y, u, c);
    }

    private static void tulisMentah(PDPageContentStream cs, PDType0Font f, String t, float x, float y, float u, Color c) throws IOException {
        cs.beginText();
        cs.setNonStrokingColor(c);
        cs.setFont(f, u);
        cs.newLineAtOffset(x, y);
        cs.showText(t);
        cs.endText();
    }

    private static float lebar(PDType0Font f, String t, float u) throws IOException {
        return f.getStringWidth(t) / 1000 * u;
    }

    /** Buang karakter yang tidak ada di font (mis. emoji) agar PDF tetap terbentuk. */
    public static String aman(PDType0Font f, String teks) {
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
        try (InputStream in = ETiketPdf.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("Font " + path + " tidak ada");
            }
            return PDType0Font.load(doc, in, true);
        }
    }
}

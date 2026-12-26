package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.service.acara.ETiketPdf;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 15.05
 */
/** Kwitansi elektronik (A5) untuk pembayaran infaq yang sudah terverifikasi. Tanpa tanda tangan atau stempel. */
public final class KwitansiInfaqPdf {

    private static final float W = PDRectangle.A5.getWidth();
    private static final float H = PDRectangle.A5.getHeight();
    private static final float M = 32;
    private static final Color AKSEN = new Color(219, 39, 119);
    private static final Color TEKS = new Color(51, 51, 51);
    private static final Color REDUP = new Color(115, 115, 115);
    private static final Locale ID = Locale.forLanguageTag("id-ID");
    static final String[] BULAN = {"Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus",
            "September", "Oktober", "November", "Desember"};

    public record Data(String noTransaksi, String nama, String npa, String jamiyyah, LocalDate tanggalBayar,
                       List<String> periode, long jumlah, String metode, String diverifikasiOleh,
                       LocalDateTime diverifikasiPada) {
    }

    private KwitansiInfaqPdf() {
    }

    public static byte[] buat(Data d) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A5);
            doc.addPage(page);
            PDType0Font biasa = font(doc, "fonts/Poppins-Medium.ttf");
            PDType0Font tebal = font(doc, "fonts/Poppins-SemiBold.ttf");
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.setNonStrokingColor(AKSEN);
                cs.addRect(0, H - 96, W, 96);
                cs.fill();
                tulis(cs, biasa, "ANNISA ONLINE · PIMPINAN PUSAT PEMUDI PERSIS", M, H - 34, 8, Color.WHITE);
                tulis(cs, tebal, "Kwitansi Infaq Anggota", M, H - 58, 18, Color.WHITE);
                tulis(cs, biasa, "No. " + d.noTransaksi(), M, H - 76, 9, Color.WHITE);

                float y = H - 128;
                List<String[]> baris = new ArrayList<>();
                baris.add(new String[]{"Telah diterima dari", d.nama() + " (NPA " + d.npa() + ")"});
                if (d.jamiyyah() != null && !d.jamiyyah().isBlank()) {
                    baris.add(new String[]{"Jam'iyyah", d.jamiyyah()});
                }
                baris.add(new String[]{"Untuk pembayaran", "Infaq anggota " + rentang(d.periode()) + " (" + d.periode().size() + " bulan)"});
                baris.add(new String[]{"Tanggal bayar", tanggal(d.tanggalBayar())});
                baris.add(new String[]{"Metode", "TRANSFER".equals(d.metode()) ? "Transfer" : "Tunai"});
                for (String[] b : baris) {
                    tulis(cs, biasa, b[0], M, y, 8.5f, REDUP);
                    y -= 13;
                    for (String l : bungkus(tebal, b[1], 10.5f, W - 2 * M)) {
                        tulis(cs, tebal, l, M, y, 10.5f, TEKS);
                        y -= 14;
                    }
                    y -= 6;
                }

                y -= 6;
                cs.setNonStrokingColor(new Color(253, 242, 248));
                cs.addRect(M, y - 62, W - 2 * M, 70);
                cs.fill();
                tulis(cs, biasa, "Jumlah", M + 12, y - 10, 8.5f, REDUP);
                tulis(cs, tebal, rupiah(d.jumlah()), M + 12, y - 32, 20, AKSEN);
                List<String> terbilang = bungkus(biasa, kapital(Terbilang.rupiah(d.jumlah())), 8.5f, W - 2 * M - 24);
                float yt = y - 46;
                for (String l : terbilang.subList(0, Math.min(2, terbilang.size()))) {
                    tulis(cs, biasa, l, M + 12, yt, 8.5f, TEKS);
                    yt -= 11;
                }

                y -= 92;
                String verif = "Diverifikasi oleh " + (d.diverifikasiOleh() == null ? "-" : d.diverifikasiOleh())
                        + (d.diverifikasiPada() == null ? "" : " pada " + d.diverifikasiPada()
                        .format(DateTimeFormatter.ofPattern("d MMMM yyyy HH.mm", ID)) + " WIB");
                for (String l : bungkus(biasa, verif, 8.5f, W - 2 * M)) {
                    tulis(cs, biasa, l, M, y, 8.5f, TEKS);
                    y -= 12;
                }

                tengah(cs, biasa, "Kwitansi elektronik ini dibuat otomatis oleh Annisa Online.", 46, 7.5f, REDUP);
                tengah(cs, tebal, "Jazakillahu khairan katsiran", 32, 8.5f, TEKS);
            }
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Kwitansi gagal dibuat: " + e.getMessage(), e);
        }
    }

    /** "2027-01".."2027-03" → "Januari–Maret 2027"; lintas tahun → "November 2027 – Februari 2028". */
    static String rentang(List<String> periode) {
        if (periode == null || periode.isEmpty()) {
            return "-";
        }
        String a = periode.getFirst();
        String b = periode.getLast();
        if (periode.size() == 1) {
            return bulan(a);
        }
        return a.substring(0, 4).equals(b.substring(0, 4))
                ? BULAN[Integer.parseInt(a.substring(5)) - 1] + "–" + bulan(b)
                : bulan(a) + " – " + bulan(b);
    }

    static String bulan(String p) {
        return BULAN[Integer.parseInt(p.substring(5, 7)) - 1] + " " + p.substring(0, 4);
    }

    static String tanggal(LocalDate t) {
        return t == null ? "-" : t.getDayOfMonth() + " " + BULAN[t.getMonthValue() - 1] + " " + t.getYear();
    }

    static String rupiah(long n) {
        return "Rp" + String.format(ID, "%,d", n);
    }

    private static String kapital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static List<String> bungkus(PDType0Font f, String teks, float u, float maks) throws IOException {
        List<String> out = new ArrayList<>();
        StringBuilder b = new StringBuilder();
        for (String kata : ETiketPdf.aman(f, teks).split(" ")) {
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
        return out;
    }

    private static void tengah(PDPageContentStream cs, PDType0Font f, String t, float y, float u, Color c) throws IOException {
        String a = ETiketPdf.aman(f, t);
        tulis(cs, f, a, (W - lebar(f, a, u)) / 2, y, u, c);
    }

    private static void tulis(PDPageContentStream cs, PDType0Font f, String t, float x, float y, float u, Color c) throws IOException {
        cs.beginText();
        cs.setNonStrokingColor(c);
        cs.setFont(f, u);
        cs.newLineAtOffset(x, y);
        cs.showText(ETiketPdf.aman(f, t));
        cs.endText();
    }

    private static float lebar(PDType0Font f, String t, float u) throws IOException {
        return f.getStringWidth(t) / 1000 * u;
    }

    private static PDType0Font font(PDDocument doc, String path) throws IOException {
        try (InputStream in = KwitansiInfaqPdf.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("Font " + path + " tidak ada");
            }
            return PDType0Font.load(doc, in, true);
        }
    }
}

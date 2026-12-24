package id.or.persis.pemudi.annisaservice.service.berkas;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.springframework.http.HttpStatus;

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
import java.util.Base64;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 05.39
 */

/** Foto profil dari formulir: dipotong 3:4 di tengah lalu diperkecil ke maks. 900×1200, disimpan sebagai JPEG. */
public final class FotoProfil {

    public static final int MAKS_BYTE = 8 * 1024 * 1024;
    static final int LEBAR = 900;
    static final int TINGGI = 1200;
    static final int SISI_MAKS = 1600;

    private FotoProfil() {
    }

    /** Terima data URL (data:image/png;base64,...) atau base64 polos. */
    public static byte[] dariDataUrl(String data) {
        if (data == null || data.isBlank()) {
            throw salah("FOTO_WAJIB", "Foto wajib diunggah.");
        }
        String b64 = data.trim();
        int koma = b64.indexOf(',');
        if (b64.startsWith("data:")) {
            if (koma < 0 || !b64.substring(0, koma).contains(";base64")) {
                throw salah("FOTO_TIDAK_VALID", "Format foto tidak dikenali.");
            }
            b64 = b64.substring(koma + 1);
        }
        if (b64.length() > MAKS_BYTE / 3 * 4 + 8) {
            throw salah("FOTO_TERLALU_BESAR", "Ukuran foto maksimal 8 MB.");
        }
        try {
            return olah(Base64.getMimeDecoder().decode(b64));
        } catch (IllegalArgumentException e) {
            throw salah("FOTO_TIDAK_VALID", "Foto tidak dapat dibaca. Gunakan JPG atau PNG.");
        }
    }

    public static byte[] olah(byte[] asli) {
        BufferedImage src = baca(asli);
        int w = src.getWidth();
        int h = src.getHeight();
        int cw = w;
        int ch = h;
        if (w * 4 > h * 3) {
            cw = h * 3 / 4;
        } else {
            ch = w * 4 / 3;
        }
        int x = (w - cw) / 2;
        int y = (h - ch) / 2;
        int ow = Math.min(LEBAR, cw);
        int oh = ow * 4 / 3;
        BufferedImage dst = new BufferedImage(ow, oh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, ow, oh, x, y, x + cw, y + ch, Color.WHITE, null);
        g.dispose();
        return jpeg(dst);
    }

    /** Foto unit jam'iyyah (kantor/kegiatan): tidak dipotong, sisi terpanjang diperkecil ke maks. {@value #SISI_MAKS} px, JPEG. */
    public static byte[] perkecil(byte[] asli) {
        BufferedImage src = baca(asli);
        int w = src.getWidth();
        int h = src.getHeight();
        double skala = Math.min(1d, (double) SISI_MAKS / Math.max(w, h));
        int ow = Math.max(1, (int) Math.round(w * skala));
        int oh = Math.max(1, (int) Math.round(h * skala));
        BufferedImage dst = new BufferedImage(ow, oh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, ow, oh, Color.WHITE, null);
        g.dispose();
        return jpeg(dst);
    }

    private static BufferedImage baca(byte[] asli) {
        BufferedImage src;
        try {
            src = asli == null ? null : ImageIO.read(new ByteArrayInputStream(asli));
        } catch (IOException e) {
            src = null;
        }
        if (src == null || src.getWidth() < 50 || src.getHeight() < 50) {
            throw salah("FOTO_TIDAK_VALID", "Foto tidak dapat dibaca. Gunakan JPG atau PNG.");
        }
        return src;
    }

    private static byte[] jpeg(BufferedImage dst) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam p = writer.getDefaultWriteParam();
        p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        p.setCompressionQuality(0.85f);
        try (MemoryCacheImageOutputStream ios = new MemoryCacheImageOutputStream(out)) {
            writer.setOutput(ios);
            writer.write(null, new IIOImage(dst, null, null), p);
        } catch (IOException e) {
            throw salah("FOTO_TIDAK_VALID", "Foto tidak dapat diproses.");
        } finally {
            writer.dispose();
        }
        return out.toByteArray();
    }

    private static BusinessException salah(String kode, String pesan) {
        return new BusinessException(HttpStatus.BAD_REQUEST, kode, pesan);
    }
}

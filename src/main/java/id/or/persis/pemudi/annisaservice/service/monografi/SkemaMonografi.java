package id.or.persis.pemudi.annisaservice.service.monografi;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 04.41
 */

/**
 * Kolom isian monografi per tingkat (classpath {@code monografi/skema.json}), mengikuti struktur produksi
 * t_monografi_* ({@code tabel = "m"}) dan t_kejamiyyahan_* ({@code tabel = "k"}). Kode unit, nama, wilayah,
 * periode, foto & SK diatur terpisah oleh {@link MonografiService}.
 */
@Component
public class SkemaMonografi {

    public static final String TABEL_MONOGRAFI = "m";
    public static final String TABEL_KEJAMIYYAHAN = "k";

    /**
     * Satu kolom isian.
     *
     * @param tipe       teks, teks_panjang, email, tel, angka, desimal, tanggal, hijriah, jam, hari, atau multi
     * @param kosong     nilai yang disimpan bila tidak diisi (untuk kolom NOT NULL yang tidak wajib)
     * @param sumberOpsi bila diisi, opsi diambil dari tabel master (saat ini: {@code pendidikan})
     */
    public record Kolom(String kolom, String label, String tipe, String bagian, String tabel, boolean wajib,
                        Integer maks, Double min, Object kosong, List<String> opsi, String sumberOpsi) {

        public boolean diMonografi() {
            return TABEL_MONOGRAFI.equals(tabel);
        }
    }

    public record Bagian(String kode, String nama) {
    }

    record Data(List<Bagian> bagian, Map<String, List<Kolom>> tingkat) {
    }

    private final List<Bagian> bagian;
    private final Map<TingkatMonografi, List<Kolom>> kolom = new EnumMap<>(TingkatMonografi.class);

    public SkemaMonografi() {
        try (InputStream in = getClass().getResourceAsStream("/monografi/skema.json")) {
            if (in == null) {
                throw new IllegalStateException("monografi/skema.json tidak ditemukan di classpath");
            }
            Data d = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                    .readValue(in, Data.class);
            this.bagian = List.copyOf(d.bagian());
            for (TingkatMonografi t : TingkatMonografi.values()) {
                List<Kolom> k = d.tingkat().get(t.kode);
                if (k == null || k.isEmpty()) {
                    throw new IllegalStateException("Skema monografi " + t.kode + " kosong");
                }
                kolom.put(t, List.copyOf(k));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal membaca monografi/skema.json", e);
        }
    }

    public List<Bagian> bagian() {
        return bagian;
    }

    public List<Kolom> kolom(TingkatMonografi t) {
        return kolom.get(t);
    }
}

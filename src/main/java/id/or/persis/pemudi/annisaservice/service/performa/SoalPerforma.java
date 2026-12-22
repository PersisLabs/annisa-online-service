package id.or.persis.pemudi.annisaservice.service.performa;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.45
 */

/**
 * Tabel soal & poin IPJ (sama untuk keempat tingkat, hanya teks pertanyaan yang berbeda), dari
 * {@code performa/soal.json} hasil ekspor {@code database/data/performa_poin.php} aplikasi lama.
 * Poin dihitung di server seperti {@code App\Support\PoinPerforma}.
 */
@Component
public class SoalPerforma {

    public record Pilihan(String label, int poin) {
    }

    public record Kategori(String kode, String nama) {
    }

    public record Soal(String kode, String kategori, List<Pilihan> pilihan, List<Pilihan> lama, Map<String, String> teks) {
        int maks() {
            return pilihan.stream().mapToInt(Pilihan::poin).max().orElse(0);
        }
    }

    /** Syarat tampil: soal/isian hanya ditanyakan bila jawaban {@code induk} sama dengan {@code nilai}. */
    public record Syarat(String induk, String nilai) {
    }

    /** Isian teks bebas (tidak dinilai). */
    public record Isian(String kode, String label, Syarat syarat) {
    }

    record Data(List<Kategori> kategori, List<Soal> soal) {
    }

    public static final Map<String, Syarat> SYARAT = Map.of("q9c", new Syarat("q7c", "Tidak Ada"));

    public static final List<Isian> ISIAN = List.of(
            new Isian("q5c", "Lokasi perpustakaan", new Syarat("q4c", "Ada")),
            new Isian("q6c", "Jumlah koleksi buku", new Syarat("q4c", "Ada")),
            new Isian("q8c", "Pelatih", new Syarat("q7c", "Ada")),
            new Isian("q10c", "Nama lembaga/pesantrennya", new Syarat("q9c", "Ada")));

    private final List<Kategori> kategori;
    private final List<Soal> soal;
    private final Map<String, Soal> perKode = new LinkedHashMap<>();

    public SoalPerforma() {
        this(SoalPerforma.class.getResourceAsStream("/performa/soal.json"));
    }

    SoalPerforma(InputStream in) {
        try (in) {
            Data d = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                    .readValue(in, Data.class);
            this.kategori = List.copyOf(d.kategori());
            this.soal = List.copyOf(d.soal());
            soal.forEach(s -> perKode.put(s.kode(), s));
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal membaca performa/soal.json", e);
        }
    }

    public List<Kategori> kategori() {
        return kategori;
    }

    public List<Soal> soal() {
        return soal;
    }

    public Soal soal(String kode) {
        return perKode.get(kode);
    }

    /** Semua kolom jawaban (q..) di tabel t_performa_*: soal bernilai + isian. */
    public List<String> kolomJawaban() {
        List<String> k = new ArrayList<>(perKode.keySet());
        ISIAN.forEach(i -> k.add(i.kode()));
        return k;
    }

    public static boolean ditanyakan(Syarat syarat, Map<String, String> jawaban) {
        return syarat == null || syarat.nilai().equals(bersih(jawaban.get(syarat.induk())));
    }

    public boolean ditanyakan(String kode, Map<String, String> jawaban) {
        return ditanyakan(SYARAT.get(kode), jawaban);
    }

    /** Label pilihan yang cocok (toleran spasi & huruf besar-kecil, termasuk jawaban versi lama), atau null. */
    public Pilihan cocok(String kode, String jawaban) {
        Soal s = perKode.get(kode);
        String j = bersih(jawaban);
        if (s == null || j.isEmpty()) {
            return null;
        }
        List<Pilihan> semua = new ArrayList<>(s.pilihan());
        if (s.lama() != null) {
            semua.addAll(s.lama());
        }
        for (Pilihan p : semua) {
            if (p.label().equals(j)) {
                return p;
            }
        }
        String n = normal(j);
        for (Pilihan p : semua) {
            if (normal(p.label()).equals(n)) {
                return p;
            }
        }
        return null;
    }

    /** Poin per kategori (c1..c6) dan total; soal bersyarat yang tidak ditanyakan bernilai 0. */
    public Map<String, Integer> hitung(Map<String, String> jawaban) {
        Map<String, Integer> hasil = new LinkedHashMap<>();
        kategori.forEach(k -> hasil.put(k.kode(), 0));
        for (Soal s : soal) {
            if (ditanyakan(s.kode(), jawaban)) {
                Pilihan p = cocok(s.kode(), jawaban.get(s.kode()));
                if (p != null) {
                    hasil.merge(s.kategori(), p.poin(), Integer::sum);
                }
            }
        }
        return hasil;
    }

    /** Poin maksimal per kategori (soal bersyarat tidak dihitung). */
    public Map<String, Integer> maksimal() {
        Map<String, Integer> maks = new LinkedHashMap<>();
        kategori.forEach(k -> maks.put(k.kode(), 0));
        soal.stream().filter(s -> !SYARAT.containsKey(s.kode()))
                .forEach(s -> maks.merge(s.kategori(), s.maks(), Integer::sum));
        return maks;
    }

    static String bersih(String s) {
        return s == null ? "" : s.trim();
    }

    private static String normal(String s) {
        return bersih(s).replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}

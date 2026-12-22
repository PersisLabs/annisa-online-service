package id.or.persis.pemudi.annisaservice.service.monografi;

import id.or.persis.pemudi.annisaservice.service.monografi.SkemaMonografi.Kolom;

import java.math.BigDecimal;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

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

/** Konversi nilai kolom monografi antara JSON API dan kolom database, beserta validasinya. */
public final class NilaiMonografi {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern TELEPON = Pattern.compile("^[0-9+()\\-\\s]+$");
    private static final Pattern TANGGAL = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final String TANGGAL_NOL = "0000-00-00";

    private NilaiMonografi() {
    }

    /**
     * Nilai siap simpan untuk satu kolom. Galat ditambahkan ke {@code galat} (nilai kembali {@code null}).
     *
     * @param opsi pilihan berlaku untuk tipe hari & multi
     * @param lama nilai tersimpan (format API, dari {@link #baca}); pilihan lama di luar opsi tetap diterima
     */
    public static Object simpan(Kolom k, List<String> opsi, Object masuk, Object lama, List<String> galat) {
        String s = teks(masuk);
        if (s.isEmpty()) {
            if (k.wajib()) {
                galat.add(k.label() + " wajib diisi.");
                return null;
            }
            return kosong(k);
        }
        int awal = galat.size();
        Object hasil = switch (k.tipe()) {
            case "angka" -> angka(k, s, galat);
            case "desimal" -> desimal(k, s, galat);
            case "tanggal" -> tanggal(k, s, galat);
            case "hijriah" -> hijriah(k, s, galat);
            case "jam" -> jam(k, s, galat);
            case "hari" -> hari(k, opsi, s, lama, galat);
            case "multi" -> multi(k, opsi, s, lama, galat);
            case "email" -> EMAIL.matcher(s).matches() ? s : salah(galat, k.label() + " tidak valid.");
            case "tel" -> TELEPON.matcher(s).matches() ? s : salah(galat, k.label() + " hanya boleh berisi angka, spasi, +, -, dan tanda kurung.");
            default -> s;
        };
        if (galat.size() == awal && hasil instanceof String v && k.maks() != null && v.length() > k.maks()) {
            return salah(galat, k.label() + " maksimal " + k.maks() + " karakter.");
        }
        return galat.size() == awal ? hasil : null;
    }

    /** Nilai kolom database (tanggal & jam sudah di-CAST ke teks) menjadi nilai JSON API. */
    public static Object baca(Kolom k, Object db) {
        if (db == null) {
            return null;
        }
        return switch (k.tipe()) {
            case "angka" -> db instanceof Number n ? (Object) n.intValue() : bilanganAtauTeks(db.toString().trim());
            case "desimal" -> db instanceof Number n ? n.doubleValue() : db;
            case "tanggal", "hijriah" -> {
                String s = db.toString().trim();
                String tgl = s.length() >= 10 ? s.substring(0, 10) : s;
                yield tgl.isEmpty() || TANGGAL_NOL.equals(tgl) ? null : tgl;
            }
            case "jam" -> {
                String s = db.toString().trim();
                yield s.length() >= 5 ? s.substring(0, 5) : s;
            }
            case "multi" -> pisah(db.toString());
            default -> db.toString();
        };
    }

    // ------------------------------------------------------------------ per tipe

    private static Object angka(Kolom k, String s, List<String> galat) {
        try {
            BigDecimal b = new BigDecimal(s.replace(',', '.'));
            if (b.signum() < 0 || b.stripTrailingZeros().scale() > 0 || b.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {
                return salah(galat, k.label() + " harus bilangan bulat 0 atau lebih.");
            }
            return b.intValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            return salah(galat, k.label() + " harus berupa angka.");
        }
    }

    private static Object desimal(Kolom k, String s, List<String> galat) {
        try {
            double d = Double.parseDouble(s.replace(',', '.'));
            if (!Double.isFinite(d)) {
                return salah(galat, k.label() + " harus berupa angka.");
            }
            if (k.min() != null && d < k.min()) {
                return salah(galat, k.label() + " minimal " + angkaRingkas(k.min()) + ".");
            }
            return d;
        } catch (NumberFormatException e) {
            return salah(galat, k.label() + " harus berupa angka.");
        }
    }

    private static Object tanggal(Kolom k, String s, List<String> galat) {
        String v = s.length() > 10 ? s.substring(0, 10) : s;
        try {
            LocalDate d = LocalDate.parse(v);
            if (d.getYear() < 1900 || d.getYear() > 2100) {
                return salah(galat, k.label() + " di luar rentang tahun 1900–2100.");
            }
            return java.sql.Date.valueOf(d);
        } catch (DateTimeParseException e) {
            return salah(galat, k.label() + " tidak valid (format tahun-bulan-tanggal).");
        }
    }

    /** Tanggal Hijriah disimpan di kolom DATE produksi sebagai teks tahun-bulan-tanggal H, mis. 1446-07-12. */
    private static Object hijriah(Kolom k, String s, List<String> galat) {
        String pesan = k.label() + " tidak valid. Tulis tahun-bulan-tanggal Hijriah, mis. 1446-07-12.";
        if (!TANGGAL.matcher(s).matches()) {
            return salah(galat, pesan);
        }
        int tahun = Integer.parseInt(s.substring(0, 4));
        int hari = Integer.parseInt(s.substring(8, 10));
        if (tahun < 1300 || tahun > 1600 || hari > 30) {
            return salah(galat, pesan);
        }
        try {
            LocalDate.parse(s);
            return s;
        } catch (DateTimeParseException e) {
            return salah(galat, pesan);
        }
    }

    private static Object jam(Kolom k, String s, List<String> galat) {
        try {
            return Time.valueOf(LocalTime.parse(s.length() == 4 ? "0" + s : s).truncatedTo(ChronoUnit.MINUTES));
        } catch (DateTimeParseException e) {
            return salah(galat, k.label() + " tidak valid (format jam:menit).");
        }
    }

    private static Object hari(Kolom k, List<String> opsi, String s, Object lama, List<String> galat) {
        String kunci = kunciHari(s);
        for (String o : opsi) {
            if (kunciHari(o).equals(kunci)) {
                return o;
            }
        }
        if (lama != null && s.equals(lama.toString())) {
            return s;
        }
        return salah(galat, k.label() + " harus salah satu dari " + String.join(", ", opsi) + ".");
    }

    private static Object multi(Kolom k, List<String> opsi, String s, Object lama, List<String> galat) {
        Set<String> lamaSet = lama instanceof Collection<?> c
                ? c.stream().map(Object::toString).collect(Collectors.toSet())
                : Set.copyOf(lama == null ? List.of() : pisah(lama.toString()));
        Set<String> hasil = new LinkedHashSet<>();
        List<String> asing = new ArrayList<>();
        for (String v : pisah(s)) {
            String cocok = opsi.stream().filter(o -> o.equalsIgnoreCase(v)).findFirst().orElse(lamaSet.contains(v) ? v : null);
            if (cocok == null) {
                asing.add(v);
            } else {
                hasil.add(cocok);
            }
        }
        if (!asing.isEmpty()) {
            return salah(galat, k.label() + ": pilihan tidak dikenal (" + String.join(", ", asing) + ").");
        }
        return hasil.isEmpty() ? kosong(k) : String.join(",", hasil);
    }

    // ------------------------------------------------------------------ bantuan

    /** Teks dari nilai JSON: daftar digabung koma, angka tanpa ".0" yang tidak perlu. */
    static String teks(Object v) {
        return switch (v) {
            case null -> "";
            case Collection<?> c -> c.stream().filter(Objects::nonNull).map(NilaiMonografi::teks)
                    .filter(x -> !x.isEmpty()).collect(Collectors.joining(","));
            case Double d -> angkaRingkas(d);
            case Float f -> angkaRingkas(f.doubleValue());
            default -> v.toString().trim();
        };
    }

    private static Object kosong(Kolom k) {
        Object v = k.kosong();
        if (v instanceof Number n && "angka".equals(k.tipe())) {
            return n.intValue();
        }
        return v;
    }

    private static List<String> pisah(String s) {
        return Arrays.stream(s.split(",")).map(String::trim).filter(x -> !x.isEmpty()).toList();
    }

    private static Object bilanganAtauTeks(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return s.isEmpty() ? null : s;
        }
    }

    private static String kunciHari(String s) {
        return s.replace("'", "").replace("’", "").trim().toLowerCase(Locale.ROOT);
    }

    private static String angkaRingkas(double d) {
        return d == Math.rint(d) && Math.abs(d) < 1e15 ? String.valueOf((long) d) : String.valueOf(d);
    }

    private static Object salah(List<String> galat, String pesan) {
        galat.add(pesan);
        return null;
    }
}

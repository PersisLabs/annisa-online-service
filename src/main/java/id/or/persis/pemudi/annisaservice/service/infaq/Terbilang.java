package id.or.persis.pemudi.annisaservice.service.infaq;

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
/** Angka → kata dalam Bahasa Indonesia, mis. 60000 → "enam puluh ribu rupiah". */
public final class Terbilang {

    private static final String[] SATUAN = {"", "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh", "delapan",
            "sembilan", "sepuluh", "sebelas"};

    private Terbilang() {
    }

    public static String rupiah(long n) {
        return (n == 0 ? "nol" : kata(n)) + " rupiah";
    }

    static String kata(long n) {
        if (n < 12) {
            return SATUAN[(int) n];
        }
        if (n < 20) {
            return kata(n - 10) + " belas";
        }
        if (n < 100) {
            return gabung(kata(n / 10) + " puluh", n % 10);
        }
        if (n < 200) {
            return gabung("seratus", n - 100);
        }
        if (n < 1_000) {
            return gabung(kata(n / 100) + " ratus", n % 100);
        }
        if (n < 2_000) {
            return gabung("seribu", n - 1_000);
        }
        if (n < 1_000_000) {
            return gabung(kata(n / 1_000) + " ribu", n % 1_000);
        }
        if (n < 1_000_000_000) {
            return gabung(kata(n / 1_000_000) + " juta", n % 1_000_000);
        }
        return gabung(kata(n / 1_000_000_000) + " miliar", n % 1_000_000_000);
    }

    private static String gabung(String depan, long sisa) {
        return sisa == 0 ? depan : depan + " " + kata(sisa);
    }
}

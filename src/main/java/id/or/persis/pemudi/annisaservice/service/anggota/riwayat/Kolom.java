package id.or.persis.pemudi.annisaservice.service.anggota.riwayat;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.44
 */
/**
 * Satu kolom riwayat anggota: nama di JSON, kolom tabel, aturan validasi.
 *
 * @param json      nama field di JSON
 * @param kolom     nama kolom di tabel (konstanta, bukan masukan pengguna)
 * @param label     nama ramah untuk pesan galat
 * @param tipe      jenis nilai
 * @param wajib     harus diisi
 * @param maks      panjang maksimum teks, atau nilai maksimum angka
 * @param pilihan   untuk {@link Tipe#PILIHAN}: kunci API -> nilai di database (urutan dipertahankan)
 * @param rujukan   untuk {@link Tipe#RUJUKAN}: tabel master yang dirujuk
 * @param nolKosong kolom NOT NULL yang memakai 0 untuk "kosong" (mis. tahun selesai yang masih berjalan)
 */
public record Kolom(String json, String kolom, String label, Tipe tipe, boolean wajib, int maks,
                    Map<String, String> pilihan, Rujukan rujukan, boolean nolKosong) {

    public enum Tipe { TEKS, TAHUN, ANGKA, TANGGAL, PILIHAN, RUJUKAN }

    /**
     * Tabel master: id dan nama ditampilkan sebagai {@code labelJson}.
     */
    public record Rujukan(String tabel, String id, String nama, String labelJson) {
    }

    static Kolom teks(String json, String kolom, String label, int maks, boolean wajib) {
        return new Kolom(json, kolom, label, Tipe.TEKS, wajib, maks, Map.of(), null, false);
    }

    static Kolom tahun(String json, String kolom, String label, boolean wajib, boolean nolKosong) {
        return new Kolom(json, kolom, label, Tipe.TAHUN, wajib, 2100, Map.of(), null, nolKosong);
    }

    static Kolom angka(String json, String kolom, String label, int maks) {
        return new Kolom(json, kolom, label, Tipe.ANGKA, false, maks, Map.of(), null, false);
    }

    static Kolom tanggal(String json, String kolom, String label, boolean wajib) {
        return new Kolom(json, kolom, label, Tipe.TANGGAL, wajib, 0, Map.of(), null, false);
    }

    /** {@code pasangan}: kunci, nilai database, kunci, nilai database, ... */
    static Kolom pilihan(String json, String kolom, String label, boolean wajib, String... pasangan) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < pasangan.length; i += 2) {
            m.put(pasangan[i], pasangan[i + 1]);
        }
        return new Kolom(json, kolom, label, Tipe.PILIHAN, wajib, 0, m, null, false);
    }

    static Kolom rujukan(String json, String kolom, String label, boolean wajib, Rujukan r) {
        return new Kolom(json, kolom, label, Tipe.RUJUKAN, wajib, 0, Map.of(), r, false);
    }
}

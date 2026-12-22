package id.or.persis.pemudi.annisaservice.service.monografi;

import id.or.persis.pemudi.annisaservice.service.monografi.SkemaMonografi.Kolom;
import org.junit.jupiter.api.Test;

import java.sql.Time;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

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
class NilaiMonografiTest {

    private static Kolom kolom(String tipe, boolean wajib, Integer maks, Double min, Object kosong, List<String> opsi) {
        return new Kolom("x", "Isian", tipe, "umum", "k", wajib, maks, min, kosong, opsi, null);
    }

    private static Object simpan(Kolom k, Object masuk, Object lama, List<String> galat) {
        return NilaiMonografi.simpan(k, k.opsi() == null ? List.of() : k.opsi(), masuk, lama, galat);
    }

    @Test
    void wajibDanNilaiKosong() {
        List<String> galat = new ArrayList<>();
        assertThat(simpan(kolom("teks", true, 10, null, null, null), "  ", null, galat)).isNull();
        assertThat(galat).containsExactly("Isian wajib diisi.");

        galat.clear();
        assertThat(simpan(kolom("teks", false, 10, null, "", null), null, null, galat)).isEqualTo("");
        assertThat(simpan(kolom("angka", false, null, null, 0, null), "", null, galat)).isEqualTo(0);
        assertThat(simpan(kolom("desimal", false, null, null, null, null), "", null, galat)).isNull();
        assertThat(galat).isEmpty();
    }

    @Test
    void angkaDesimalDanPanjangTeks() {
        List<String> galat = new ArrayList<>();
        assertThat(simpan(kolom("angka", false, null, null, null, null), 12.0, null, galat)).isEqualTo(12);
        assertThat(simpan(kolom("angka", false, null, null, null, null), "-1", null, galat)).isNull();
        assertThat(simpan(kolom("angka", false, null, null, null, null), "1,5", null, galat)).isNull();
        assertThat(simpan(kolom("desimal", false, null, 0.0, null, null), "2,75", null, galat)).isEqualTo(2.75);
        assertThat(simpan(kolom("desimal", false, null, 0.0, null, null), "-3", null, galat)).isNull();
        assertThat(simpan(kolom("desimal", false, null, null, null, null), "-6.9", null, galat)).isEqualTo(-6.9);
        assertThat(simpan(kolom("teks", false, 3, null, null, null), "abcd", null, galat)).isNull();
        assertThat(galat).hasSize(4);
    }

    @Test
    void tanggalHijriahDanJam() {
        List<String> galat = new ArrayList<>();
        assertThat(simpan(kolom("tanggal", true, null, null, null, null), "2025-03-18", null, galat))
                .isEqualTo(java.sql.Date.valueOf("2025-03-18"));
        assertThat(simpan(kolom("hijriah", true, null, null, null, null), "1446-07-12", null, galat)).isEqualTo("1446-07-12");
        assertThat(simpan(kolom("jam", true, null, null, null, null), "8:30", null, galat)).isEqualTo(Time.valueOf("08:30:00"));
        assertThat(galat).isEmpty();

        assertThat(simpan(kolom("hijriah", true, null, null, null, null), "2025-03-18", null, galat)).isNull();
        assertThat(simpan(kolom("hijriah", true, null, null, null, null), "1446-02-30", null, galat)).isNull();
        assertThat(simpan(kolom("tanggal", true, null, null, null, null), "18/03/2025", null, galat)).isNull();
        assertThat(simpan(kolom("jam", true, null, null, null, null), "25:00", null, galat)).isNull();
        assertThat(galat).hasSize(4);
    }

    @Test
    void hariMengikutiEjaanTingkat() {
        List<String> galat = new ArrayList<>();
        Kolom pj = kolom("hari", true, null, null, null, List.of("Kamis", "Jumat", "Sabtu"));
        Kolom pc = kolom("hari", true, null, null, null, List.of("Kamis", "Jum'at", "Sabtu"));
        assertThat(simpan(pj, "Jum'at", null, galat)).isEqualTo("Jumat");
        assertThat(simpan(pc, "jumat", null, galat)).isEqualTo("Jum'at");
        assertThat(simpan(pc, "Minggu", "Minggu", galat)).isEqualTo("Minggu");
        assertThat(galat).isEmpty();
        assertThat(simpan(pc, "Minggu", null, galat)).isNull();
        assertThat(galat).hasSize(1);
    }

    @Test
    void multiPilihanDisimpanDipisahKoma() {
        List<String> galat = new ArrayList<>();
        Kolom k = kolom("multi", false, 191, null, null, List.of("ALUMNI", "ANGGOTA"));
        assertThat(simpan(k, List.of("anggota", "ALUMNI", "anggota"), null, galat)).isEqualTo("ANGGOTA,ALUMNI");
        assertThat(simpan(k, "ALUMNI, Lainnya", List.of("Lainnya"), galat)).isEqualTo("ALUMNI,Lainnya");
        assertThat(simpan(k, List.of(), null, galat)).isNull();
        assertThat(galat).isEmpty();
        assertThat(simpan(k, "ALUMNI,TAMU", null, galat)).isNull();
        assertThat(galat).singleElement().asString().contains("TAMU");
    }

    @Test
    void bacaNilaiDatabase() {
        assertThat(NilaiMonografi.baca(kolom("hijriah", true, null, null, null, null), "0000-00-00")).isNull();
        assertThat(NilaiMonografi.baca(kolom("tanggal", true, null, null, null, null), "2024-09-21 20:33:55")).isEqualTo("2024-09-21");
        assertThat(NilaiMonografi.baca(kolom("jam", true, null, null, null, null), "06:48:00")).isEqualTo("06:48");
        assertThat(NilaiMonografi.baca(kolom("angka", true, null, null, null, null), "5")).isEqualTo(5);
        assertThat(NilaiMonografi.baca(kolom("multi", false, null, null, null, null), "SD,SMP")).isEqualTo(List.of("SD", "SMP"));
        assertThat(NilaiMonografi.baca(kolom("desimal", false, null, null, null, null), new java.math.BigDecimal("9.00"))).isEqualTo(9.0);
    }
}

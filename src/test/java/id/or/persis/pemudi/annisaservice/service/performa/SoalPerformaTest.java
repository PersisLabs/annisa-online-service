package id.or.persis.pemudi.annisaservice.service.performa;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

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
class SoalPerformaTest {

    private final SoalPerforma soal = new SoalPerforma();

    static Map<String, String> jawabanMaks(SoalPerforma soal) {
        Map<String, String> j = new HashMap<>();
        for (SoalPerforma.Soal s : soal.soal()) {
            j.put(s.kode(), s.pilihan().stream().max((a, b) -> Integer.compare(a.poin(), b.poin())).orElseThrow().label());
        }
        return j;
    }

    @Test
    void dataSoalLengkapUntukEmpatTingkat() {
        assertThat(soal.soal()).hasSize(67);
        assertThat(soal.kolomJawaban()).hasSize(71).contains("q5c", "q6c", "q8c", "q10c", "q7f", "q28d");
        assertThat(soal.kategori()).extracting(SoalPerforma.Kategori::kode).containsExactly("c1", "c2", "c3", "c4", "c5", "c6");
        assertThat(soal.soal()).allSatisfy(s -> assertThat(s.teks()).containsKeys("pw", "pd", "pc", "pj"));
    }

    @Test
    void poinMaksimalSamaDenganAplikasiLama() {
        assertThat(soal.maksimal()).containsExactly(Map.entry("c1", 120), Map.entry("c2", 100), Map.entry("c3", 200),
                Map.entry("c4", 280), Map.entry("c5", 100), Map.entry("c6", 280));
    }

    @Test
    void jawabanTerbaikMenghasilkanPoinMaksimal() {
        Map<String, String> j = jawabanMaks(soal);
        j.put("q7c", "Ada");
        assertThat(soal.hitung(j)).isEqualTo(soal.maksimal());
    }

    @Test
    void soalBersyaratHanyaDihitungBilaDitanyakan() {
        Map<String, String> j = new HashMap<>(Map.of("q7c", "Ada", "q9c", "Ada"));
        int denganAda = soal.hitung(j).get("c3");
        j.put("q7c", "Tidak Ada");
        int denganTidakAda = soal.hitung(j).get("c3");
        assertThat(denganAda).isEqualTo(40);
        assertThat(denganTidakAda).isEqualTo(20 + 40);
    }

    @Test
    void cocokToleranSpasiHurufDanJawabanLama() {
        assertThat(soal.cocok("q1a", "  utuh   SESUAI sk ")).isNotNull()
                .satisfies(p -> assertThat(p.label()).isEqualTo("Utuh sesuai SK"));
        assertThat(soal.cocok("q10b", "Setiap kegiatan ada publikasi")).isNotNull()
                .satisfies(p -> assertThat(p.poin()).isEqualTo(10));
        assertThat(soal.cocok("q1a", "ngawur")).isNull();
        assertThat(soal.cocok("q1a", "")).isNull();
        assertThat(soal.cocok("tidak_ada", "Ada")).isNull();
    }
}

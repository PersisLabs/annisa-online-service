package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.Bulan;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.Jeda;
import id.or.persis.pemudi.annisaservice.service.infaq.KalkulatorInfaq.Tarif;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 12.12
 */
class KalkulatorInfaqTest {

    private static final List<Tarif> TARIF = List.of(new Tarif(YearMonth.of(2027, 1), 20_000));

    @Test
    void setiapBulanSejakMulaiTermasukBulanBerjalan() {
        List<Bulan> b = KalkulatorInfaq.kewajiban(YearMonth.of(2027, 1), YearMonth.of(2027, 6), List.of(), TARIF);
        assertThat(b).hasSize(6);
        assertThat(b.getFirst().periode()).isEqualTo(YearMonth.of(2027, 1));
        assertThat(KalkulatorInfaq.total(b)).isEqualTo(120_000);
    }

    @Test
    void lintasTahun() {
        List<Bulan> b = KalkulatorInfaq.kewajiban(YearMonth.of(2027, 11), YearMonth.of(2028, 2), List.of(), TARIF);
        assertThat(b).extracting(Bulan::periode).containsExactly(
                YearMonth.of(2027, 11), YearMonth.of(2027, 12), YearMonth.of(2028, 1), YearMonth.of(2028, 2));
    }

    @Test
    void sebelumMulaiKosong() {
        assertThat(KalkulatorInfaq.kewajiban(YearMonth.of(2027, 1), YearMonth.of(2026, 12), List.of(), TARIF)).isEmpty();
    }

    @Test
    void bulanTanpaTarifTidakDihitung() {
        List<Bulan> b = KalkulatorInfaq.kewajiban(YearMonth.of(2026, 11), YearMonth.of(2027, 2), List.of(), TARIF);
        assertThat(b).extracting(Bulan::periode).containsExactly(YearMonth.of(2027, 1), YearMonth.of(2027, 2));
    }

    @Test
    void masaJedaDilewati() {
        List<Jeda> jeda = List.of(new Jeda(YearMonth.of(2027, 3), YearMonth.of(2027, 5)));
        List<Bulan> b = KalkulatorInfaq.kewajiban(YearMonth.of(2027, 1), YearMonth.of(2027, 6), jeda, TARIF);
        assertThat(b).extracting(Bulan::periode).containsExactly(
                YearMonth.of(2027, 1), YearMonth.of(2027, 2), YearMonth.of(2027, 5), YearMonth.of(2027, 6));
    }

    @Test
    void jedaBerjalanMenghentikanKewajiban() {
        List<Jeda> jeda = List.of(new Jeda(YearMonth.of(2027, 4), null));
        assertThat(KalkulatorInfaq.kewajiban(YearMonth.of(2027, 1), YearMonth.of(2027, 12), jeda, TARIF)).hasSize(3);
    }

    @Test
    void jedaKosongTidakBerpengaruh() {
        List<Jeda> jeda = List.of(new Jeda(YearMonth.of(2027, 3), YearMonth.of(2027, 3)));
        assertThat(KalkulatorInfaq.kewajiban(YearMonth.of(2027, 1), YearMonth.of(2027, 4), jeda, TARIF)).hasSize(4);
    }

    @Test
    void perubahanTarifTidakMengubahBulanSebelumnya() {
        List<Tarif> tarif = List.of(new Tarif(YearMonth.of(2028, 1), 25_000), new Tarif(YearMonth.of(2027, 1), 20_000));
        List<Bulan> b = KalkulatorInfaq.kewajiban(YearMonth.of(2027, 11), YearMonth.of(2028, 2), List.of(), tarif);
        assertThat(b).extracting(Bulan::nominal).containsExactly(20_000L, 20_000L, 25_000L, 25_000L);
        assertThat(KalkulatorInfaq.total(b)).isEqualTo(90_000);
    }
}

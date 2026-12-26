package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
class AturanInfaqTest {

    @Test
    void anggotaLamaMulaiJanuari2027() {
        assertThat(AturanInfaq.tanggalMulai(LocalDateTime.of(2025, 5, 15, 0, 0))).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(AturanInfaq.tanggalMulai(LocalDateTime.of(2026, 12, 28, 10, 0))).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(AturanInfaq.tanggalMulai(null)).isEqualTo(LocalDate.of(2027, 1, 1));
    }

    @Test
    void anggotaBaruMulaiBulanRegDate() {
        assertThat(AturanInfaq.tanggalMulai(LocalDateTime.of(2027, 1, 31, 23, 59))).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(AturanInfaq.tanggalMulai(LocalDateTime.of(2027, 3, 15, 9, 0))).isEqualTo(LocalDate.of(2027, 3, 1));
    }

    @Test
    void hanyaActiveDanKosongYangWajib() {
        assertThat(AturanInfaq.wajib(StatusAktif.ACTIVE)).isTrue();
        assertThat(AturanInfaq.wajib(null)).isTrue();
        assertThat(AturanInfaq.wajib(StatusAktif.MENINGGAL)).isFalse();
        assertThat(AturanInfaq.wajib(StatusAktif.MUTASI)).isFalse();
        assertThat(AturanInfaq.wajib(StatusAktif.NON_ACTIVE)).isFalse();
    }
}

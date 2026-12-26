package id.or.persis.pemudi.annisaservice.service.infaq;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
 * Time: 15.05
 */
class KwitansiInfaqPdfTest {

    @Test
    void rentangBulan() {
        assertThat(KwitansiInfaqPdf.rentang(List.of("2027-01"))).isEqualTo("Januari 2027");
        assertThat(KwitansiInfaqPdf.rentang(List.of("2027-01", "2027-02", "2027-03"))).isEqualTo("Januari–Maret 2027");
        assertThat(KwitansiInfaqPdf.rentang(List.of("2027-11", "2028-02"))).isEqualTo("November 2027 – Februari 2028");
    }

    @Test
    void terbilang() {
        assertThat(Terbilang.rupiah(20_000)).isEqualTo("dua puluh ribu rupiah");
        assertThat(Terbilang.rupiah(240_000)).isEqualTo("dua ratus empat puluh ribu rupiah");
        assertThat(Terbilang.rupiah(111_000)).isEqualTo("seratus sebelas ribu rupiah");
        assertThat(Terbilang.rupiah(1_500_000)).isEqualTo("satu juta lima ratus ribu rupiah");
        assertThat(Terbilang.rupiah(1_000)).isEqualTo("seribu rupiah");
    }

    @Test
    void membuatPdf() {
        byte[] pdf = KwitansiInfaqPdf.buat(new KwitansiInfaqPdf.Data("INF-202701-000007", "Fulanah Contoh", "27.0001",
                "PC Andir", LocalDate.of(2027, 1, 5), List.of("2027-01", "2027-02", "2027-03"), 60_000, "TRANSFER",
                "Hasanah Contoh (NPA 21.0099)", LocalDateTime.of(2027, 1, 6, 9, 30)));
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        assertThat(KwitansiInfaqPdf.rupiah(60_000)).isEqualTo("Rp60.000");
    }
}

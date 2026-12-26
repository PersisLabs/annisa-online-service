package id.or.persis.pemudi.annisaservice.dto.infaq;

import java.time.LocalDate;
import java.util.List;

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
/**
 * Kewajiban infaq seorang anggota sampai bulan {@code sampai} (format yyyy-MM). Pembayaran belum
 * diperhitungkan (tahap berikutnya), jadi {@code totalNominal} adalah kewajiban kotor.
 */
public record KewajibanInfaqDto(String npa, String nama, String statusAktif, boolean wajib,
                                LocalDate tanggalMulai, String sampai, List<JedaInfaqDto> jeda,
                                List<Bulan> bulan, int totalBulan, long totalNominal) {

    public record Bulan(String periode, long nominal) {
    }
}

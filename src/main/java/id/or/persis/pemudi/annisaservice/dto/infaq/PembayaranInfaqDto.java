package id.or.persis.pemudi.annisaservice.dto.infaq;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 13.58
 */
/** Satu transaksi infaq beserta bulan-bulan yang dilunasinya (format yyyy-MM). */
public record PembayaranInfaqDto(long id, String noTransaksi, String npa, String nama, LocalDate tanggalBayar,
                                 long jumlah, int jumlahBulan, List<String> periode, String metode, String catatan,
                                 String status, String sumber, String namaPc,
                                 String dicatatOleh, LocalDateTime dicatatPada,
                                 String diverifikasiOleh, LocalDateTime diverifikasiPada,
                                 String dibatalkanOleh, LocalDateTime dibatalkanPada, String alasan,
                                 boolean adaBukti) {
}

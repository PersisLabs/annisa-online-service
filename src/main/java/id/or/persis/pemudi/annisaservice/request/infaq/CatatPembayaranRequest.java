package id.or.persis.pemudi.annisaservice.request.infaq;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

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
/**
 * Catat pembayaran infaq. Server memilih {@code jumlahBulan} bulan tertua yang belum terbayar dan menghitung nominalnya;
 * {@code jumlahDiharapkan} (opsional) = nominal pratinjau di layar, ditolak bila berbeda.
 */
public record CatatPembayaranRequest(
        @NotBlank(message = "NPA wajib diisi") String npa,
        @NotNull(message = "Jumlah bulan wajib diisi") @Min(value = 1, message = "Minimal 1 bulan")
        @Max(value = 24, message = "Maksimal 24 bulan sekali bayar") Integer jumlahBulan,
        @NotNull(message = "Tanggal bayar wajib diisi") LocalDate tanggalBayar,
        @NotBlank(message = "Metode wajib diisi") String metode,
        @Size(max = 255, message = "Catatan maksimal 255 karakter") String catatan,
        Long jumlahDiharapkan) {
}

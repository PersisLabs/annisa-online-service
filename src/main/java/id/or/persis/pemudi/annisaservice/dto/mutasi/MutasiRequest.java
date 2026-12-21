package id.or.persis.pemudi.annisaservice.dto.mutasi;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.52
 */
/**
 * Permintaan mutasi. PC asal tidak dikirim klien: diambil dari PC anggota saat ini.
 *
 * @param tanggal {@code yyyy-MM-dd} atau {@code yyyy-MM-dd'T'HH:mm}
 */
public record MutasiRequest(@NotBlank(message = "NPA wajib diisi") @Size(max = 32) String npa,
                            @NotBlank(message = "PC tujuan wajib diisi") @Size(max = 10) String tujuan,
                            @NotBlank(message = "Tanggal mutasi wajib diisi") String tanggal) {
}

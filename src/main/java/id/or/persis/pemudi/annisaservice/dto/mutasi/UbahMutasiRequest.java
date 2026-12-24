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
 * Date: 25/12/26
 * Time: 06.50
 */

/** Ubah mutasi: PC tujuan & tanggal (anggota & PC asal tetap). */
public record UbahMutasiRequest(@NotBlank(message = "PC tujuan wajib diisi") @Size(max = 10) String tujuan,
                                @NotBlank(message = "Tanggal mutasi wajib diisi") String tanggal) {
}

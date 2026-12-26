package id.or.persis.pemudi.annisaservice.request.infaq;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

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
/** Alasan pembatalan/penolakan pembayaran infaq (wajib, tercatat di jejak audit). */
public record AlasanRequest(
        @NotBlank(message = "Alasan wajib diisi")
        @Size(min = 5, max = 255, message = "Alasan 5–255 karakter") String alasan) {
}

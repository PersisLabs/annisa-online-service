package id.or.persis.pemudi.annisaservice.dto.master;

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
 * Time: 05.45
 */
public record OtonomRequest(
        @NotBlank(message = "Nama otonom wajib diisi.")
        @Size(max = 20, message = "Nama otonom maksimal 20 karakter.")
        String nama) {
}

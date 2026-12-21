package id.or.persis.pemudi.annisaservice.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 04.40
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Ganti kata sandi user yang sedang login")
public class ChangePasswordRequest {
    @NotBlank(message = "Kata sandi lama wajib diisi")
    private String oldPassword;

    @NotBlank(message = "Kata sandi baru wajib diisi")
    @Size(min = 8, max = 72, message = "Kata sandi baru 8–72 karakter")
    private String newPassword;
}

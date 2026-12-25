package id.or.persis.pemudi.annisaservice.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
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
 * Time: 08.45
 */

/** ID token (credential) dari Google Identity Services. */
@Schema(description = "Login dengan Google: ID token dari Google Identity Services")
public record GoogleLoginRequest(@NotBlank(message = "Credential Google wajib diisi") @Size(max = 4096) String credential,
                                 Boolean rememberMe) {
}

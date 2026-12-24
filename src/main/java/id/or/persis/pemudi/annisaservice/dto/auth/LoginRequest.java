package id.or.persis.pemudi.annisaservice.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Login Request DTO
 * <p>
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 09/10/25
 * Time: 15.45
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Login request with NPA and password")
public class LoginRequest {

    @NotBlank(message = "NPA is required")
    @Schema(description = "Nomor Pokok Anggota (Member ID)", example = "10012345", required = true)
    private String npa;

    @NotBlank(message = "Password is required")
    @Schema(description = "User password", example = "password123", required = true)
    private String password;

    @Schema(description = "Ingat saya di perangkat ini: token berlaku 30 hari (bawaan 1 jam)", example = "false")
    private Boolean rememberMe;

    public LoginRequest(String npa, String password) {
        this(npa, password, null);
    }
}

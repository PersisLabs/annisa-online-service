package id.or.persis.pemudi.annisaservice.dto.auth;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Login Response DTO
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
@Schema(description = "Login response with JWT token and user information")
public class LoginResponse {

    @Schema(description = "JWT access token", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
    private String accessToken;

    @Schema(description = "Token type", example = "Bearer")
    private String tokenType;

    @Schema(description = "Token expiration time in seconds", example = "3600")
    private Long expiresIn;

    @Schema(description = "User's NPA (Nomor Pokok Anggota)", example = "10012345")
    private String npa;

    @Schema(description = "User's full name", example = "Siti Nurhaliza")
    private String nama;

    @Schema(description = "User's email", example = "siti.nurhaliza@example.com")
    private String email;

    @Schema(description = "Nama role user (t_role.name)", example = "[\"admin_pw\"]")
    private List<String> roles;

    @Schema(description = "Permission dari semua role aktif, format modul.aksi", example = "[\"anggota.read_pw\"]")
    private List<String> permissions;

    @Schema(description = "Cakupan wilayah data yang boleh diakses")
    private CakupanWilayah wilayah;

    @Schema(description = "Login timestamp")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime loginAt;
}

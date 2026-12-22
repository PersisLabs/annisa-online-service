package id.or.persis.pemudi.annisaservice.dto.pengaturan;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.23
 */
public record RoleRequest(
        @NotBlank @Size(max = 191) @Pattern(regexp = "[a-z0-9_]+", message = "hanya huruf kecil, angka dan garis bawah") String name,
        @NotBlank @Size(max = 191) String displayName,
        @Size(max = 191) String description,
        Boolean aktif) {
}

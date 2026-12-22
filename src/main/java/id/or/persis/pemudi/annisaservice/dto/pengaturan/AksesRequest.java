package id.or.persis.pemudi.annisaservice.dto.pengaturan;

import jakarta.validation.constraints.NotNull;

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
/** Role tunggal (seperti syncRoles di aplikasi lama) dan status akun. */
public record AksesRequest(@NotNull Integer roleId, @NotNull Boolean aktif) {
}

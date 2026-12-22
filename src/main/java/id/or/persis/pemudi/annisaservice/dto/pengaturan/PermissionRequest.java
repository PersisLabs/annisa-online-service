package id.or.persis.pemudi.annisaservice.dto.pengaturan;

import jakarta.validation.constraints.NotNull;

import java.util.List;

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
/** Seluruh permission role (`modul.aksi`); permission lama yang tidak ada di daftar dicabut. */
public record PermissionRequest(@NotNull List<String> permissions) {
}

package id.or.persis.pemudi.annisaservice.dto.pengaturan;

import jakarta.validation.constraints.Email;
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
/** Field kosong/null tidak diubah. */
public record UserUbahRequest(@Email @Size(max = 50) String email, @Size(min = 8, max = 72) String password) {
}

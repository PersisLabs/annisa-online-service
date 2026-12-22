package id.or.persis.pemudi.annisaservice.dto.pengaturan;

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
/** Role beserta permission aktifnya (`modul.aksi`) dan jumlah user yang memakainya. */
public record RoleDto(int id, String name, String displayName, String description, boolean aktif,
                      List<String> permissions, long jumlahUser) {
}

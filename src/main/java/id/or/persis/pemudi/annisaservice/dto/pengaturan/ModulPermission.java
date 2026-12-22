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
public record ModulPermission(String modul, List<String> aksi) {
}

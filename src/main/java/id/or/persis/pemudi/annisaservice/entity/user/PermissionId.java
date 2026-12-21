package id.or.persis.pemudi.annisaservice.entity.user;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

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
/** Primary key komposit t_permission_role: (role_id, module, permission). */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class PermissionId implements Serializable {
    private Integer role;
    private String module;
    private String permission;
}

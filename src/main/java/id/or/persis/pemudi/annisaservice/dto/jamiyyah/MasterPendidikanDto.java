package id.or.persis.pemudi.annisaservice.dto.jamiyyah;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 04.03
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MasterPendidikanDto {
    @NotNull(message = "Jenjang Pendidikan id is Mandatory")
    private Integer id;

    private String pendidikan;
}

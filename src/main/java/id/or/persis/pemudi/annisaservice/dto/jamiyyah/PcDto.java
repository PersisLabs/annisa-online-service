package id.or.persis.pemudi.annisaservice.dto.jamiyyah;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for Pimpinan Cabang (PC)
 * <p>
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 10/10/25
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PcDto {

    private String kdPc;

    private String namaPc;
}

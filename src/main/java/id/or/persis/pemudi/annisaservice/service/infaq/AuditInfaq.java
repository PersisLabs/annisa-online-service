package id.or.persis.pemudi.annisaservice.service.infaq;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 13.58
 */
/** Jejak audit infaq: siapa melakukan apa, kapan, dari IP mana, dengan data sebelum dan sesudah. */
@Component
@RequiredArgsConstructor
public class AuditInfaq {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final JdbcTemplate jdbc;

    public void catat(String entitas, Object idEntitas, String aksi, Map<String, ?> lama, Map<String, ?> baru,
                      String oleh, String ip) {
        jdbc.update("insert into t_infaq_audit (entitas, id_entitas, aksi, data_lama, data_baru, oleh, ip) values (?, ?, ?, ?, ?, ?, ?)",
                entitas, String.valueOf(idEntitas), aksi, json(lama), json(baru), oleh, ip);
    }

    static String json(Map<String, ?> m) {
        if (m == null) {
            return null;
        }
        try {
            return JSON.writeValueAsString(m);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Data audit tidak bisa diubah ke JSON", e);
        }
    }
}

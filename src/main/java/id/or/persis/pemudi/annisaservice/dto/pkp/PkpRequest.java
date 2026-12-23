package id.or.persis.pemudi.annisaservice.dto.pkp;

import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 04.14
 */

/** Ubah peserta PKP / TAM. tanggalSelesai hanya untuk TAM; nilai yang tidak dikirim tidak diubah, string kosong mengosongkan. */
public record PkpRequest(String lokasi, String tanggal, String tanggalSelesai, Map<String, String> nilai) {
}

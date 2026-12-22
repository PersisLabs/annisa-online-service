package id.or.persis.pemudi.annisaservice.dto.ajuan;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 05.23
 */

/**
 * Hasil persetujuan ajuan.
 *
 * @param anggotaDiperbarui jumlah anggota yang heregistrasinya ditandai sudah bayar (heregistrasi saja)
 * @param npaTidakDikenal   NPA di Excel yang tidak ditemukan di data anggota (heregistrasi saja)
 */
public record SetujuiAjuanDto(long id, String status, int anggotaDiperbarui, List<String> npaTidakDikenal) {
}

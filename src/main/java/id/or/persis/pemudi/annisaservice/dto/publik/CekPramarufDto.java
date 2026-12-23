package id.or.persis.pemudi.annisaservice.dto.publik;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 05.39
 */

/** Hasil cek email pra ma'ruf: nama & nomor HP tersamar (mis. 0812****881). */
public record CekPramarufDto(String nama, String telepon, boolean sudahCaang) {
}

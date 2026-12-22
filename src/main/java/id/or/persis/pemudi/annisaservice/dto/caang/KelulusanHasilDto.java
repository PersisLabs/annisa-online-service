package id.or.persis.pemudi.annisaservice.dto.caang;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 05.00
 */

/**
 * @param npa        NPA anggota baru bila lulus
 * @param idAnggota  id anggota baru bila lulus
 */
public record KelulusanHasilDto(long id, String kelulusan, String npa, String idAnggota) {
}

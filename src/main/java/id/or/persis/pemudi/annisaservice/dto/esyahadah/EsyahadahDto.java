package id.or.persis.pemudi.annisaservice.dto.esyahadah;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 04.44
 */

/** e-Syahadah yang sudah terbit. refId: id anggota (ma'ruf), id muhadloroh (pra ma'ruf), atau id peserta PKP. */
public record EsyahadahDto(long id, String jenis, String refId, String nomor, String npa, String nama, String email,
                           String namaPc, String tempat, String tanggal, String dibuat) {
}

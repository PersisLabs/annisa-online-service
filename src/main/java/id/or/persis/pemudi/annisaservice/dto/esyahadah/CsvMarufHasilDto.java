package id.or.persis.pemudi.annisaservice.dto.esyahadah;

import java.util.List;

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

/** Hasil unggah CSV ma'ruf: baris yang diterbitkan (baru/diperbarui) dan yang dilewati. */
public record CsvMarufHasilDto(List<Terbit> diterbitkan, List<Lewat> dilewati) {

    public record Terbit(int baris, String npa, String nama, String nomor, boolean baru) {
    }

    public record Lewat(int baris, String npa, String alasan) {
    }
}

package id.or.persis.pemudi.annisaservice.dto.master;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 05.45
 */
/**
 * Satu pimpinan jam'iyyah (PW, PD, atau PC) beserta induk & ringkasan jumlahnya.
 *
 * @param jenjang      PW, PD, atau PC
 * @param jumlahBawah  jumlah PD (untuk PW) atau PC (untuk PD); 0 untuk PC
 * @param jumlahAnggota anggota aktif (belum dihapus) yang terdaftar di pimpinan ini
 */
public record PimpinanDto(
        String jenjang,
        String kode,
        String nama,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd") LocalDate diresmikan,
        String kdPw,
        String namaPw,
        String kdPd,
        String namaPd,
        long jumlahBawah,
        long jumlahAnggota) {
}

package id.or.persis.pemudi.annisaservice.dto.master;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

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
 * Data tambah/ubah PW, PD, atau PC.
 * {@code kdPw} wajib untuk PD, {@code kdPd} wajib untuk PC; diabaikan untuk jenjang lain.
 */
public record PimpinanRequest(
        @NotBlank(message = "Kode wajib diisi.")
        @Size(max = 25, message = "Kode maksimal 25 karakter.")
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "Kode hanya boleh huruf, angka, titik, minus, atau garis bawah.")
        String kode,
        @NotBlank(message = "Nama wajib diisi.")
        @Size(max = 100, message = "Nama maksimal 100 karakter.")
        String nama,
        @NotNull(message = "Tanggal diresmikan wajib diisi.")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        LocalDate diresmikan,
        String kdPw,
        String kdPd) {
}

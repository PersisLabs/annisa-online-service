package id.or.persis.pemudi.annisaservice.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 04.40
 */
/**
 * Cakupan data user menurut role-nya: PP melihat semua, PW/PD/PC/PJ hanya wilayahnya,
 * anggota biasa hanya datanya sendiri. Kode yang tidak membatasi bernilai null.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Cakupan wilayah data yang boleh diakses user")
public class CakupanWilayah {
    @Schema(description = "PP, PW, PD, PC, PJ atau ANGGOTA", example = "PW")
    private String tingkat;
    private String pw;
    private String namaPw;
    private String pd;
    private String namaPd;
    private String pc;
    private String namaPc;
    private String pj;
    private String namaPj;
    @Schema(description = "Diisi bila cakupan hanya data pribadi")
    private String npa;
}

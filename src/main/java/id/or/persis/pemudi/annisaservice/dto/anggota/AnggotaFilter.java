package id.or.persis.pemudi.annisaservice.dto.anggota;

import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.GolDarah;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.service.anggota.JenisKeanggotaan;
import id.or.persis.pemudi.annisaservice.service.anggota.StatusMerital;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.17
 */
/**
 * Filter daftar anggota dari query string. Semua opsional.
 *
 * @param npa   awalan NPA, mis. {@code 21.} atau {@code 21.0002}
 * @param nama  sebagian nama (tanpa beda huruf besar/kecil)
 * @param pw    kode PW
 * @param pd    kode PD
 * @param pc    kode PC
 */
public record AnggotaFilter(
        String npa,
        String nama,
        StatusMerital statusMerital,
        GolDarah golDarah,
        String email,
        String noTelpon,
        StatusAktif statusAktif,
        Short levelPkp,
        JenisKeanggotaan jenisKeanggotaan,
        String statusHer,
        String pw,
        String pd,
        String pc) {

    public static AnggotaFilter kosong() {
        return new AnggotaFilter(null, null, null, null, null, null, null, null, null, null, null, null, null);
    }
}

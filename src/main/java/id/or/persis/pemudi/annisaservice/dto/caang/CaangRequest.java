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

/** Data calon anggota yang dapat diubah admin. Tanggal berformat yyyy-MM-dd. */
public record CaangRequest(String nama, String email, String tempatLahir, String tanggalLahir, String pekerjaan,
                           String statusMerital, String golDarah, Integer pendidikanTerakhir,
                           String noTelpon, String noTelpon2, String alamat,
                           String provinsi, String kota, String kecamatan, String desa,
                           String pw, String pd, String pc, String kodePj, String namaPj,
                           String tempatMaruf, String tanggalMarufMulai, String tanggalMarufSelesai) {
}

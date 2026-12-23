package id.or.persis.pemudi.annisaservice.dto.publik;

import id.or.persis.pemudi.annisaservice.dto.caang.CaangRequest;

import java.util.List;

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

/**
 * Formulir publik caang / pra ma'ruf. diri memakai bentuk yang sama dengan ubah data caang; foto berupa data URL
 * (data:image/jpeg;base64,...). captcha = token reCAPTCHA v2; situs = honeypot (harus kosong).
 */
public record PendaftaranCalonRequest(CaangRequest diri, String foto, List<Keluarga> keluarga, List<Pendidikan> pendidikan,
                                      List<Organisasi> organisasi, String captcha, String situs) {

    /** hubungan: Ayah/Ibu/Istri/Suami/Anak; statusAnggota: Anggota / Bukan Anggota. */
    public record Keluarga(String nama, String hubungan, String statusAnggota, Integer jumlahAnak, String alamat,
                           String keterangan) {
    }

    /** jenis: Formal / Non Formal. */
    public record Pendidikan(Integer idMasterPendidikan, String instansi, String jurusan, Integer tahunMasuk,
                             Integer tahunKeluar, String jenis) {
    }

    public record Organisasi(String nama, String jabatan, String tingkat, Integer tahunMulai, Integer tahunSelesai,
                             String lokasi) {
    }
}

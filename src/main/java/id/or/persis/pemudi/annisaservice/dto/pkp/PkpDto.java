package id.or.persis.pemudi.annisaservice.dto.pkp;

import java.util.List;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 04.14
 */

/**
 * Peserta PKP / TAM. Nilai berkunci camelCase (mis. kepemimpinan, teamBuilding) bernilai A–D atau null.
 * Kelulusan: LULUS, TIDAK_LULUS, atau BELUM bila ada nilai yang kosong. foto: nama berkas foto anggota (default.png = bawaan).
 */
public record PkpDto(long id, String npa, String nama, String email, String noTelpon, String lokasi, String tanggal,
                     String tanggalSelesai, String status, Map<String, String> nilai, String kelulusan, String pw,
                     String namaPw, String pd, String namaPd, String pc, String namaPc, String tanggalDaftar,
                     List<Berkas> berkas, String foto) {

    public record Berkas(long id, String jenis, String nama) {
    }
}

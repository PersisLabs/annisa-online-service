package id.or.persis.pemudi.annisaservice.dto.monografi;

import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 04.41
 */

/**
 * Satu monografi beserta data kejamiyyahannya.
 *
 * @param foto             nama berkas foto kantor (bila ada)
 * @param fileSk           nama berkas SK (bila ada)
 * @param adaKejamiyyahan  false bila baris t_kejamiyyahan_* belum ada (data lama); disimpan saat diubah
 * @param data             nilai kolom sesuai skema tingkat
 */
public record MonografiDto(long id, String tingkat, String kode, String nama,
                           String pw, String namaPw, String pd, String namaPd, String pc, String namaPc,
                           String provinsi, String namaProvinsi, String kota, String namaKota,
                           String kecamatan, String namaKecamatan, String desa, String namaDesa,
                           String periodeMulai, String periodeAkhir, String foto, String fileSk,
                           boolean adaKejamiyyahan, Map<String, Object> data) {
}

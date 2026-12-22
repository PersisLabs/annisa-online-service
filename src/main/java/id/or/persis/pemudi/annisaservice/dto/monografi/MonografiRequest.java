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
 * Isi monografi.
 *
 * @param kode  kode PW/PD/PC; untuk PJ kode PJ (maks. 6 karakter)
 * @param namaPj nama PJ (khusus PJ)
 * @param pc    PC induk (khusus PJ)
 * @param kota  kota/kabupaten (PD, PC, PJ)
 * @param data  nilai kolom sesuai skema tingkat (kunci = nama kolom), mis. {@code ketua}, {@code anggota_biasa}
 */
public record MonografiRequest(String kode, String namaPj, String pc,
                               String provinsi, String kota, String kecamatan, String desa,
                               String periodeMulai, String periodeAkhir,
                               Map<String, Object> data) {
}

package id.or.persis.pemudi.annisaservice.dto.performa;

import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.45
 */

/**
 * Satu survei Index Performa Jam'iyyah. Tanggal berformat ISO ({@code yyyy-MM-dd}, {@code lastSurvey}
 * {@code yyyy-MM-ddTHH:mm:ss}); {@code poin} berisi c1..c6, {@code totalPoin} null bila belum pernah dihitung.
 */
public record PerformaDto(
        long id,
        String tingkat,
        String kode,
        String nama,
        String pw, String namaPw,
        String pd, String namaPd,
        String pc, String namaPc,
        String ketua,
        String noHp,
        String alamat,
        String provinsi, String namaProvinsi,
        String kota, String namaKota,
        String kecamatan, String namaKecamatan,
        String desa, String namaDesa,
        String periodeMulai,
        String periodeAkhir,
        String lastSurvey,
        Integer totalPoin,
        Map<String, Integer> poin,
        Map<String, String> jawaban,
        String foto) {
}

package id.or.persis.pemudi.annisaservice.dto.ajuan;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 05.23
 */

/**
 * Ajuan rekap caang atau heregistrasi. Struktur PW/PD/PC diambil dari anggota pengaju (lewat NPA);
 * {@code jumlah} hanya untuk rekap caang.
 */
public record AjuanDto(long id, String npa, String nama, String email, String noHp, Integer jumlah, String tanggalMaruf,
                       String tanggalAjuan, String status, String namaAnggota, String pw, String namaPw, String pd,
                       String namaPd, String pc, String namaPc, List<Berkas> berkas) {

    /** {@code id}: "excel"/"foto" untuk kolom lama, selain itu id baris tabel berkas; {@code jenis}: excel/image. */
    public record Berkas(String id, String jenis, String nama) {
    }
}

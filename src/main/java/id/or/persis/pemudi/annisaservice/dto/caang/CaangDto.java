package id.or.persis.pemudi.annisaservice.dto.caang;

import java.util.List;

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

/**
 * Calon anggota (t_caang). {@code statusMerital}: SINGLE, MENIKAH, JANDA (tersimpan DUDA di produksi).
 * {@code kelulusan} null selama belum ditentukan. Riwayat hanya diisi pada detail.
 */
public record CaangDto(long id, String nama, String email, String tempatLahir, String tanggalLahir, String pekerjaan,
                       String statusMerital, String golDarah, Integer pendidikanTerakhir, String namaPendidikan,
                       String noTelpon, String noTelpon2, String alamat,
                       String provinsi, String namaProvinsi, String kota, String namaKota,
                       String kecamatan, String namaKecamatan, String desa, String namaDesa,
                       String pw, String namaPw, String pd, String namaPd, String pc, String namaPc,
                       String kodePj, String namaPj, String tempatMaruf, String tanggalMarufMulai, String tanggalMarufSelesai,
                       String tanggalDaftar, String status, String kelulusan, String foto,
                       List<Keluarga> keluarga, List<Pendidikan> pendidikan, List<Organisasi> organisasi) {

    public record Keluarga(String nama, String hubungan, Integer jumlahAnak, String alamat, String keterangan,
                           String statusAnggota) {
    }

    public record Pendidikan(String jenjang, String instansi, String jurusan, Integer tahunMasuk, Integer tahunKeluar,
                             String jenis) {
    }

    public record Organisasi(String nama, String jabatan, String tingkat, Integer tahunMulai, Integer tahunSelesai,
                             String lokasi) {
    }
}

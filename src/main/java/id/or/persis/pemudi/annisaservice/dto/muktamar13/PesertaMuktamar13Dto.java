package id.or.persis.pemudi.annisaservice.dto.muktamar13;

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
 * Time: 10.25
 */

/** DTO peserta & peninjau utusan Muktamar XIII, kuota utusan, dan pergantian. status: peserta / peninjau. */
public final class PesertaMuktamar13Dto {

    private PesertaMuktamar13Dto() {
    }

    public record Utusan(long id, String kode, String status, String labelStatus, String komisi, String labelKomisi, String utusan,
                         String labelUtusan, String npa, String nama, String noHp, String email, String pc, String pd, String pw,
                         String didaftarkanOleh, String menggantikan, boolean punyaFoto, String nametagTerkirimAt, String pengingatFotoAt,
                         String checkedInAt, String createdAt) {
    }

    public record RingkasanKuota(int kuota, int terpakai, int sisa) {
    }

    /** Pilihan utusan anggota: tingkat PW/PD/PC/LHK beserta nama wilayah dan sisa kuotanya. */
    public record PilihanUtusan(String tingkat, String nama, int kuota, int terpakai, int sisa) {
    }

    public record UkuranFoto(int lebar, int tinggi) {
    }

    /**
     * Halaman pendaftaran diri. pendaftaran: data diri bila sudah terdaftar (status apa pun); fotoRendah: ukuran foto profil bila terlalu
     * kecil untuk name tag; cakupanTambah: label cakupan panel tambah (null = tidak boleh menambah); pesanAkun: alasan tidak bisa mendaftar.
     */
    public record Halaman(String status, String labelStatus, String waktu, String tempat, List<Muktamar13Dto.Opsi> komisi,
                          Utusan pendaftaran, UkuranFoto fotoRendah, boolean terhubung, boolean admin, String cakupanTambah,
                          List<String> utusanTersedia, List<PilihanUtusan> pilihanUtusan) {
    }

    public record Daftar(String utusan, String komisi) {
    }

    public record UbahKomisi(String komisi) {
    }

    /** Hasil cari anggota untuk panel tambah; kuota per tingkat utusan; terdaftar: "Peserta · Komisi A - ..." bila sudah terdaftar. */
    public record Calon(String idAnggota, String npa, String nama, String noHp, String email, String statusAktif, String pc, String pd, String pw,
                        String lhk, Map<String, RingkasanKuota> kuota, String terdaftar) {
    }

    public record BarisTambah(String idAnggota, String komisi, String utusan) {
    }

    public record Tambah(List<BarisTambah> peserta) {
    }

    public record HasilTambah(List<String> berhasil, List<String> dilewati, String pesan) {
    }

    public record Pengganti(String npa, String nama, String noHp, String email, String pc, String pd, String pw) {
    }

    public record Ganti(String npa, String alasan) {
    }

    /** Satu baris tabel kuota: jenjang LHK/PW/PD/PC; tingkat = indentasi (0 PW & LHK, 1 PD, 2 PC). */
    public record BarisKuota(String jenjang, String kode, String nama, int tingkat, int kuotaPeserta, int kuotaPeninjau, int terpakaiPeserta,
                             int terpakaiPeninjau, String keterangan) {
    }

    public record TotalKuota(int kuotaPeserta, int kuotaPeninjau, int terpakaiPeserta, int terpakaiPeninjau) {
    }

    public record HalamanKuota(List<BarisKuota> baris, boolean bisaUbah, TotalKuota total, int tanpaUtusan) {
    }

    public record NilaiKuota(String jenjang, String kode, Integer peserta, Integer peninjau) {
    }

    public record UbahKuota(List<NilaiKuota> kuota) {
    }

    public record Jumlah(int jumlah, String pesan) {
    }
}

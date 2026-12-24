package id.or.persis.pemudi.annisaservice.dto.acara;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.05
 */

/** DTO formulir publik seminar & talkshow. */
public final class AcaraPublikDto {

    private AcaraPublikDto() {
    }

    public record Info(String slug, String nama, String judul, String tema, String pengisi, String waktu, String tempat,
                       int kuota, int terisi, int sisa, int kuotaCadangan, int sisaCadangan, boolean penuh,
                       boolean cadanganDibuka, int batasBayarJam) {
    }

    public record Anggota(String npa, String nama, String pc) {
    }

    /** jalur: utama / cadangan. statusAnggota: anggota / simpatisan / otonom / umum. */
    public record Daftar(String jalur, String statusAnggota, String npa, String namaLengkap, String noHp, String email,
                         String jenisKelamin, Integer usia, Integer infaq, String captcha, String situs) {
    }

    public record Hasil(String registrationId, String nama, String status, Integer nomorAntrean, String tandaTiket, String pesan) {
    }

    public record Bayar(String registrationId, String nama, String status, String batasBayar, boolean lewatTenggat,
                        String tandaTiket) {
    }

    public record Tiket(String registrationId, String nama, String statusAnggota, String npa, String pc, String status,
                        String checkedInAt, String tandaTiket) {
    }

    public record Checkin(String registrationId, String nama, String statusAnggota, String npa, String pc,
                          boolean sudahSebelumnya, String checkedInAt) {
    }
}

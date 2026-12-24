package id.or.persis.pemudi.annisaservice.dto.acara;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.34
 */

/** Funwalk: tanpa kuota & tanpa bayar; peserta anggota menyertakan ketua regu (PC/PD/PW). */
public final class FunwalkDto {

    private FunwalkDto() {
    }

    /** jersey: tautan wa.me pemesanan jersey, null bila belum diatur. */
    public record Info(String slug, String nama, String judul, String tema, String pengisi, String waktu, String tempat, String jersey) {
    }

    /** statusAnggota: anggota / simpatisan / otonom / umum. */
    public record Daftar(String statusAnggota, String npa, String namaLengkap, String noHp, String email, String jenisKelamin, Integer usia,
                         String namaPendamping, String noKontakPendamping, String captcha, String situs) {
    }

    /** Waktu dalam ISO-8601 UTC. */
    public record Peserta(long id, String registrationId, String statusAnggota, String npa, String nama, String noHp, String email,
                          String namaPc, String namaPendamping, String noKontakPendamping, String jenisKelamin, Integer usia,
                          String checkedInAt, String createdAt) {
    }
}

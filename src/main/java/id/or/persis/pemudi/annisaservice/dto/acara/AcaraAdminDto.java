package id.or.persis.pemudi.annisaservice.dto.acara;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.15
 */

/** DTO halaman admin seminar & talkshow. */
public final class AcaraAdminDto {

    private AcaraAdminDto() {
    }

    /** Waktu dalam ISO-8601 (UTC). */
    public record Peserta(long id, String registrationId, String status, Integer nomorAntrean, String statusAnggota, String npa,
                          String nama, String noHp, String email, String namaPc, String jenisKelamin, Integer usia, Integer infaq,
                          boolean adaBukti, String checkedInAt, String esyahadahSentAt, String createdAt, String linkBayar,
                          String batasBayar) {
    }

    public record Ringkasan(int kuota, int terisi, int sisa, int kuotaCadangan, int terisiCadangan, boolean esyahadah) {
    }

    public record Daftar(Ringkasan ringkasan, List<Peserta> peserta) {
    }

    public record Naikkan(String registrationId, String linkBayar, String batasBayar, String pesan) {
    }

    public record Jumlah(int jumlah, String pesan) {
    }
}

package id.or.persis.pemudi.annisaservice.dto.auth;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 19.23
 */

/** DTO daftar akun, aktivasi, dan lupa kata sandi (publik). */
public final class AkunPublikDto {

    private AkunPublikDto() {
    }

    public record CekNpa(String npa) {
    }

    /** email: email data anggota yang disamarkan; belumAktif: akun sudah dibuat tapi belum diaktivasi. */
    public record Anggota(String npa, String nama, String email, boolean belumAktif) {
    }

    public record Daftar(String npa, String password, String captcha, String situs) {
    }

    public record Lupa(String identitas, String captcha, String situs) {
    }

    public record Token(String token) {
    }

    public record Reset(String token, String password) {
    }

    public record Akun(String npa, String nama) {
    }

    public record Pesan(String pesan) {
    }
}

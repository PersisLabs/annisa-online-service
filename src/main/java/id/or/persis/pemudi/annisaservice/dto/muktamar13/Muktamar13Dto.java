package id.or.persis.pemudi.annisaservice.dto.muktamar13;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.50
 */

/** Pendaftaran Muktamar XIII. Waktu admin dalam ISO-8601 UTC, waktu publik dalam teks WIB. */
public final class Muktamar13Dto {

    private Muktamar13Dto() {
    }

    public record InfoPenggembira(String waktu, String tempat, int kuota, int terisi, int sisa) {
    }

    /** HP & email disamarkan (formulir publik). */
    public record CekAnggota(String npa, String nama, String noHp, String email, String pc, String pd, String pw, boolean terdaftar) {
    }

    /** kategori: ANGGOTA / SIMPATISAN. */
    public record DaftarPenggembira(String kategori, String npa, String namaLengkap, String noHp, String email, String kdPw, String kdPd,
                                    String kdPc, String captcha, String situs) {
    }

    /** kategori: OTONOM / UMUM. */
    public record DaftarUndangan(String kategori, String npaNiat, String namaLengkap, String delegasi, String noHp, String email,
                                 String captcha, String situs) {
    }

    public record Hasil(String kode, String nama, String pesan) {
    }

    /** jenis: penggembira / undangan. */
    public record Tiket(String kode, String jenis, String kategori, String nama, String npa, String delegasi, String pc, String pd,
                        String pw, String waktu, String tempat, String checkedInAt, String urlCheckin) {
    }

    public record Penggembira(long id, String kode, String kategori, String npa, String nama, String noHp, String email, String pc,
                              String pd, String pw, String checkedInAt, String createdAt) {
    }

    public record Undangan(long id, String kode, String kategori, String npaNiat, String nama, String delegasi, String noHp, String email,
                           String checkedInAt, String createdAt) {
    }
}

package id.or.persis.pemudi.annisaservice.dto.infaq;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 17.18
 */
public final class PengingatInfaqDto {

    private PengingatInfaqDto() {
    }

    /** Status pengingat tunggakan dalam cakupan pengguna. */
    public record Status(boolean aktif, String jadwal, int calon, int calonBerkontak, int terkirimBulanIni, String bulanIni) {
    }

    /** Hasil kirim contoh ke kontak pengguna sendiri (kontak disamarkan). */
    public record HasilUji(String kanal, String telp, String email, boolean dariTunggakanSendiri) {
    }
}

package id.or.persis.pemudi.annisaservice.dto.muktamar13;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 11.16
 */

/** DTO perhitungan suara Muktamar XIII. */
public final class SuaraMuktamar13Dto {

    private SuaraMuktamar13Dto() {
    }

    /** foto: path API foto kandidat (relatif terhadap basis API), null bila tanpa foto. */
    public record Kandidat(long id, Integer nomorUrut, String nama, String label, String foto, int suara, double persen, boolean unggul) {
    }

    /** unggul: label kandidat teratas bila tidak seri; diperbarui: jam WIB HH:mm:ss. */
    public record Hasil(int total, int jumlahKandidat, String unggul, boolean seri, List<Kandidat> kandidat, String diperbarui) {
    }

    public record Reset(String konfirmasi) {
    }
}

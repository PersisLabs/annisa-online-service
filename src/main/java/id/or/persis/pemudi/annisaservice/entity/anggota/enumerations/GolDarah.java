package id.or.persis.pemudi.annisaservice.entity.anggota.enumerations;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 15/04/21
 * Time: 07.12
 */
public enum GolDarah {
    A, B, AB, O,
    /** Disimpan "-" seperti formulir calon anggota & aplikasi Laravel. */
    TIDAK_TAHU;

    /** Label tampilan / ekspor. */
    public String label() {
        return this == TIDAK_TAHU ? "Tidak tahu" : name();
    }
}

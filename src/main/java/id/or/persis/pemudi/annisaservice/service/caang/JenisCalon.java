package id.or.persis.pemudi.annisaservice.service.caang;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 05.41
 */

/**
 * Calon dengan alur persetujuan berjenjang yang sama: calon anggota (caang) dan pendaftar pra ma'ruf (muhadloroh).
 * Riwayat ada di tabel {@code <tabel>_keluarga/_pendidikan/_organisasi} dengan kolom induk {@link #kolomId}.
 */
public enum JenisCalon {
    /** Status merital JANDA tersimpan sebagai DUDA di enum t_caang produksi. */
    CAANG("t_caang", "id_caang", "caang", "Calon anggota", true, "DUDA"),
    MUHADLOROH("t_muhadloroh", "id_muhadloroh", "muhadloroh", "Pendaftar pra ma'ruf", false, "JANDA");

    final String tabel;
    final String kolomId;
    final String modulIzin;
    final String label;
    /** Hanya caang yang punya penetapan kelulusan (menjadi anggota). */
    final boolean adaKelulusan;
    /** Nilai enum status_merital untuk JANDA di tabel ini. */
    final String nilaiJanda;

    JenisCalon(String tabel, String kolomId, String modulIzin, String label, boolean adaKelulusan, String nilaiJanda) {
        this.tabel = tabel;
        this.kolomId = kolomId;
        this.modulIzin = modulIzin;
        this.label = label;
        this.adaKelulusan = adaKelulusan;
        this.nilaiJanda = nilaiJanda;
    }

    String izin(String aksi) {
        return modulIzin + "." + aksi;
    }

    String riwayat(String bagian) {
        return tabel + "_" + bagian;
    }
}

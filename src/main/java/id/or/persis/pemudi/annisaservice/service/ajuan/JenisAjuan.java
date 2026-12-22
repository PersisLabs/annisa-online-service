package id.or.persis.pemudi.annisaservice.service.ajuan;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 05.23
 */

/** Ajuan dengan pola tabel & alur sama: rekap caang (data-registrasi) dan heregistrasi. */
public enum JenisAjuan {
    REKAP_CAANG("t_rekap_caang", "t_rekap_caang_file", "rekap_caang_id", "registrasi/", "rekapcaang", "Rekap caang"),
    HEREGISTRASI("t_her_registration", "t_her_registration_file", "her_registration_id", "heregistrasi/", "herregistrasi", "Heregistrasi");

    final String tabel;
    final String tabelBerkas;
    final String kolomInduk;
    final String folderS3;
    final String modulIzin;
    final String label;

    JenisAjuan(String tabel, String tabelBerkas, String kolomInduk, String folderS3, String modulIzin, String label) {
        this.tabel = tabel;
        this.tabelBerkas = tabelBerkas;
        this.kolomInduk = kolomInduk;
        this.folderS3 = folderS3;
        this.modulIzin = modulIzin;
        this.label = label;
    }

    String izin(String aksi) {
        return modulIzin + "." + aksi;
    }

    /** Kunci S3: {@code folder/path_folder/nama} (path_folder boleh kosong). */
    String kunci(String pathFolder, String nama) {
        return folderS3 + (pathFolder == null || pathFolder.isBlank() ? "" : pathFolder + "/") + nama;
    }
}

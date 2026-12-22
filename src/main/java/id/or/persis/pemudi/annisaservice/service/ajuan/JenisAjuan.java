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
    HEREGISTRASI("t_her_registration", "t_her_registration_file", "her_registration_id", "heregistrasi/", "herregistrasi", "Heregistrasi"),
    /** Modul rekapmuhadloroh tidak punya izin approve/setstatus; keduanya memakai .update. */
    REKAP_MUHADLOROH("t_rekap_muhadloroh", "t_rekap_muhadloroh_file", "rekap_muhadloroh_id", "registrasi/", "rekapmuhadloroh",
            "Rekap pra ma'ruf");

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
        if (this == REKAP_MUHADLOROH && (aksi.equals("approve") || aksi.equals("setstatus"))) {
            return modulIzin + ".update";
        }
        return modulIzin + "." + aksi;
    }

    /** Rekap (caang/pra ma'ruf) punya kolom jumlah & tanggal ma'ruf; heregistrasi tidak. */
    boolean rekap() {
        return this != HEREGISTRASI;
    }

    /** Kunci S3: {@code folder/path_folder/nama} (path_folder boleh kosong). */
    String kunci(String pathFolder, String nama) {
        return folderS3 + (pathFolder == null || pathFolder.isBlank() ? "" : pathFolder + "/") + nama;
    }
}

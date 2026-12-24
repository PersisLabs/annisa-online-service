package id.or.persis.pemudi.annisaservice.service.esyahadah;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 04.44
 */

/**
 * Jenis e-Syahadah yang aktif. Referensi: ma'ruf → id_anggota, pra ma'ruf → id_muhadloroh, PKP → id t_pkp1.
 * Penomoran memakai tabel counter lama masing-masing.
 */
public enum JenisSyahadah {
    MARUF("t_esyahadah_maruf", "id_anggota", "t_temp_last_no_urut_esyahadah", "id_anggota",
            "ESyahadah_Maruf.jpg", "Ma'ruf"),
    PRAMARUF("t_esyahadah_pramaruf", "id_muhadloroh", "t_temp_last_no_urut_esyahadah_pramaruf", "id_muhadloroh",
            "ESyahadah_Pra-Maruf.jpg", "Pra Ma'ruf"),
    PKP1("t_esyahadah_pkp1", "id_pkp1", "t_temp_last_no_urut_esyahadah_pkp1", null,
            "ESyahadah_PKP.jpg", "PKP"),
    /** TAM (PKP 2). Latar resmi ESyahadah_TAM.jpg diunggah PP ke folder statis S3. */
    TAM("t_esyahadah_pkp2", "id_pkp2", "t_temp_last_no_urut_esyahadah_pkp2", null,
            "ESyahadah_TAM.jpg", "TAM");

    final String tabel;
    final String kolomRef;
    final String tabelCounter;
    /** Kolom referensi terakhir di tabel counter (null bila tidak dicatat). */
    final String kolomRefCounter;
    final String latar;
    public final String label;

    JenisSyahadah(String tabel, String kolomRef, String tabelCounter, String kolomRefCounter, String latar, String label) {
        this.tabel = tabel;
        this.kolomRef = kolomRef;
        this.tabelCounter = tabelCounter;
        this.kolomRefCounter = kolomRefCounter;
        this.latar = latar;
        this.label = label;
    }

    /** Jenis pelatihan kader (PKP / TAM): nomor urut saja, nilai, dan tempat/tanggal dari data pelatihan. */
    public boolean pelatihan() {
        return this == PKP1 || this == TAM;
    }

    /** Nama berkas PDF untuk unduhan/lampiran. */
    String namaBerkas(String nama) {
        String n = nama == null ? "peserta" : nama.replaceAll("[^A-Za-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return "E-Syahadah_" + name().charAt(0) + name().substring(1).toLowerCase() + "_" + (n.isEmpty() ? "peserta" : n) + ".pdf";
    }
}

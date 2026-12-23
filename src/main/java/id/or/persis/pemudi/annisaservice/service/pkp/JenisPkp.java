package id.or.persis.pemudi.annisaservice.service.pkp;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 04.14
 */

/** PKP (t_pkp1) dan TAM (t_pkp2): alur sama, beda kolom nilai. Kunci nilai camelCase dipetakan ke kolom tabel. */
public enum JenisPkp {
    PKP1("t_pkp1", "pkp1", "peserta PKP", false, nilai(
            "kepemimpinan", "kepemimpinan",
            "manajemenOrganisasi", "manajemen_organisasi",
            "teknikMasalah", "teknik_menyelesaikan_masalah")),
    PKP2("t_pkp2", "pkp2", "peserta TAM", true, nilai(
            "teamBuilding", "team_building",
            "trainerSkill", "trainer_skill",
            "eksplorasiMinatBakat", "eksplorasi_minat_bakat",
            "diskusi", "diskusi"));

    final String tabel;
    final String modulIzin;
    final String label;
    /** Khusus TAM: tanggal selesai & berkas (bukti transfer, surat rekomendasi). */
    final boolean tam;
    final Map<String, String> kolomNilai;

    JenisPkp(String tabel, String modulIzin, String label, boolean tam, Map<String, String> kolomNilai) {
        this.tabel = tabel;
        this.modulIzin = modulIzin;
        this.label = label;
        this.tam = tam;
        this.kolomNilai = kolomNilai;
    }

    String izin(String aksi) {
        return modulIzin + "." + aksi;
    }

    private static Map<String, String> nilai(String... kv) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put(kv[i], kv[i + 1]);
        }
        return m;
    }
}

package id.or.persis.pemudi.annisaservice.service.performa;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Locale;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 23/12/26
 * Time: 03.45
 */

/**
 * Tingkat Index Performa Jam'iyyah: tabel {@code t_performa_*}, kolom kode unit & ketua, serta kolom wilayah
 * administratif yang wajib diisi (PW sampai provinsi, PD kota, PC kecamatan, PJ desa).
 */
public enum TingkatPerforma {
    PW("pw", 1, "kd_pw", "ketua_pw", List.of("provinsi")),
    PD("pd", 2, "kd_pd", "ketua_pd", List.of("provinsi", "kota")),
    PC("pc", 3, "kd_pc", "ketua_pc", List.of("provinsi", "kota", "kecamatan")),
    PJ("pj", 4, "kd_pj", "ketua_pj", List.of("provinsi", "kota", "kecamatan", "desa"));

    public final String kode;
    /** 1 = PW .. 4 = PJ, dipakai untuk membandingkan dengan cakupan wilayah user. */
    public final int level;
    public final String kolomUnit;
    public final String kolomKetua;
    public final List<String> kolomWilayah;

    TingkatPerforma(String kode, int level, String kolomUnit, String kolomKetua, List<String> kolomWilayah) {
        this.kode = kode;
        this.level = level;
        this.kolomUnit = kolomUnit;
        this.kolomKetua = kolomKetua;
        this.kolomWilayah = kolomWilayah;
    }

    public String tabel() {
        return "t_performa_" + kode;
    }

    public String izin(String aksi) {
        return "indexperforma" + kode + "." + aksi;
    }

    public boolean punyaPd() {
        return level >= 2;
    }

    public boolean punyaPc() {
        return level >= 3;
    }

    public static TingkatPerforma dari(String s) {
        if (s != null) {
            for (TingkatPerforma t : values()) {
                if (t.kode.equals(s.trim().toLowerCase(Locale.ROOT))) {
                    return t;
                }
            }
        }
        throw new BusinessException(HttpStatus.NOT_FOUND, "TINGKAT_TIDAK_DIKENAL", "Tingkat tidak dikenal: " + s);
    }
}

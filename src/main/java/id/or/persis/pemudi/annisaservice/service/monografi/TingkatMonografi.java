package id.or.persis.pemudi.annisaservice.service.monografi;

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
 * Time: 04.41
 */
public enum TingkatMonografi {
    PW("pw", 1, "kd_pw", "nama_pw", "foto", List.of("provinsi")),
    PD("pd", 2, "kd_pd", "nama_pd", "foto", List.of("provinsi", "kota")),
    PC("pc", 3, "kd_pc", null, "foto", List.of("provinsi", "kota", "kecamatan")),
    PJ("pj", 4, "kode_pj", "nama_pj", "photo", List.of("provinsi", "kabupaten", "kecamatan", "desa"));

    public final String kode;
    /** 1 = PW .. 4 = PJ, dibandingkan dengan tingkat cakupan wilayah user. */
    public final int level;
    /** Kolom kode unit di t_monografi_* dan t_kejamiyyahan_*. */
    public final String kolomUnit;
    /** Kolom nama unit yang wajib diisi di kedua tabel (PC tidak punya). */
    public final String kolomNama;
    public final String kolomFoto;
    /** Kolom wilayah administratif berjenjang; sama di kedua tabel. */
    public final List<String> kolomWilayah;

    TingkatMonografi(String kode, int level, String kolomUnit, String kolomNama, String kolomFoto, List<String> kolomWilayah) {
        this.kode = kode;
        this.level = level;
        this.kolomUnit = kolomUnit;
        this.kolomNama = kolomNama;
        this.kolomFoto = kolomFoto;
        this.kolomWilayah = kolomWilayah;
    }

    public String tabelMonografi() {
        return "t_monografi_" + kode;
    }

    public String tabelKejamiyyahan() {
        return "t_kejamiyyahan_" + kode;
    }

    /** Kolom di t_kejamiyyahan_* yang menunjuk id monografi. */
    public String kolomRujukan() {
        return "kd_monografi_" + kode;
    }

    public String izin(String aksi) {
        return "monografi" + kode + "." + aksi;
    }

    public boolean punyaPd() {
        return level >= 2;
    }

    public boolean punyaPc() {
        return level >= 3;
    }

    public static TingkatMonografi dari(String s) {
        if (s != null) {
            for (TingkatMonografi t : values()) {
                if (t.kode.equals(s.trim().toLowerCase(Locale.ROOT))) {
                    return t;
                }
            }
        }
        throw new BusinessException(HttpStatus.NOT_FOUND, "TINGKAT_TIDAK_DIKENAL", "Tingkat tidak dikenal: " + s);
    }
}

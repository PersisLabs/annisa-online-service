package id.or.persis.pemudi.annisaservice.service.master;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.springframework.http.HttpStatus;

import java.util.Locale;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 05.55
 */
/** Jenjang pimpinan yang punya tabel master: PW (t_pw), PD (t_pd), PC (t_pc). */
public enum Jenjang {
    PW("masterpw", "PW"), PD("masterpd", "PD"), PC("masterpc", "PC");

    private final String modul;
    private final String label;

    Jenjang(String modul, String label) {
        this.modul = modul;
        this.label = label;
    }

    /** Nama permission untuk aksi ini, mis. {@code masterpd.update}. */
    public String izin(String aksi) {
        return modul + "." + aksi;
    }

    public String label() {
        return label;
    }

    public static Jenjang dari(String s) {
        try {
            return Jenjang.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Jenjang tidak dikenal: " + s);
        }
    }
}

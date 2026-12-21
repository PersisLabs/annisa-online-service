package id.or.persis.pemudi.annisaservice.util;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 05.50
 */
/**
 * Cek izin aksi dari klaim JWT: superadmin selalu boleh, role lain butuh permission persis
 * (mis. {@code masterpw.create}). Sama dengan aturan aplikasi Laravel lama.
 */
public final class Akses {

    public static final String PESAN_DITOLAK = "Afwan, ukhti tidak memiliki akses untuk aksi ini.";

    private Akses() {
    }

    public static boolean boleh(Jwt jwt, String permission) {
        if (jwt == null) {
            return false;
        }
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles != null && roles.contains("superadmin")) {
            return true;
        }
        List<String> permissions = jwt.getClaimAsStringList("permissions");
        return permissions != null && permissions.contains(permission);
    }

    /** Boleh bila punya salah satu permission berawalan {@code awalan}, mis. {@code anggota.read_}. */
    public static boolean bolehSalahSatu(Jwt jwt, String awalan) {
        if (jwt == null) {
            return false;
        }
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles != null && roles.contains("superadmin")) {
            return true;
        }
        List<String> permissions = jwt.getClaimAsStringList("permissions");
        return permissions != null && permissions.stream().anyMatch(p -> p.startsWith(awalan));
    }

    public static void wajibSalahSatu(Jwt jwt, String awalan) {
        if (!bolehSalahSatu(jwt, awalan)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "FORBIDDEN", PESAN_DITOLAK);
        }
    }

    public static void wajib(Jwt jwt, String permission) {
        if (!boleh(jwt, permission)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "FORBIDDEN", PESAN_DITOLAK);
        }
    }
}

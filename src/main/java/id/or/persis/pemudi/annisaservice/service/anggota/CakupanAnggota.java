package id.or.persis.pemudi.annisaservice.service.anggota;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.service.auth.CakupanResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.17
 */
/**
 * Cakupan wilayah pengguna untuk modul anggota, dihitung ulang tiap permintaan dari klaim
 * {@code roles} dan data anggota pengguna (token tidak menyimpan wilayah), sama seperti
 * {@code AuthService.profil}.
 */
@Component
@RequiredArgsConstructor
public class CakupanAnggota {

    public static final String PESAN_DI_LUAR = "Afwan, data anggota ini di luar cakupan wilayah ukhti.";

    private final AnggotaRepository anggotaRepository;

    public CakupanWilayah dari(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null) {
            roles = List.of();
        }
        String tingkat = CakupanResolver.tingkat(roles);
        if (CakupanResolver.PP.equals(tingkat)) {
            return CakupanWilayah.builder().tingkat(CakupanResolver.PP).build();
        }
        Anggota a = anggotaRepository.findByNpaAndDeletedAtIsNull(jwt.getSubject()).orElse(null);
        if (a == null) {
            return CakupanWilayah.builder().tingkat(CakupanResolver.ANGGOTA).npa(jwt.getSubject()).build();
        }
        return CakupanResolver.resolve(roles, new CakupanResolver.Asal(
                a.getNpa(),
                a.getPw() != null ? a.getPw().getKdPw() : null, null,
                a.getPd() != null ? a.getPd().getKdPd() : null, null,
                a.getPc() != null ? a.getPc().getKdPc() : null, null,
                a.getPj(), null));
    }

    /** Apakah anggota {@code a} berada dalam cakupan {@code c}. Kode kosong di cakupan = tidak mencakup apa pun. */
    public static boolean mencakup(CakupanWilayah c, Anggota a) {
        if (c == null || a == null) {
            return false;
        }
        String t = c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
        return switch (t) {
            case CakupanResolver.PP -> true;
            case CakupanResolver.PW -> sama(c.getPw(), a.getPw() != null ? a.getPw().getKdPw() : null);
            case CakupanResolver.PD -> sama(c.getPd(), a.getPd() != null ? a.getPd().getKdPd() : null);
            case CakupanResolver.PC -> sama(c.getPc(), a.getPc() != null ? a.getPc().getKdPc() : null);
            case CakupanResolver.PJ -> sama(c.getPc(), a.getPc() != null ? a.getPc().getKdPc() : null)
                    && sama(c.getPj(), a.getPj());
            default -> sama(c.getNpa(), a.getNpa());
        };
    }

    public static void wajibMencakup(CakupanWilayah c, Anggota a) {
        if (!mencakup(c, a)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "DI_LUAR_CAKUPAN", PESAN_DI_LUAR);
        }
    }

    private static boolean sama(String milikPengguna, String milikAnggota) {
        return milikPengguna != null && !milikPengguna.isBlank() && Objects.equals(milikPengguna, milikAnggota);
    }
}

package id.or.persis.pemudi.annisaservice.service.auth;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;

import java.util.Collection;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 04.42
 */
/**
 * Menentukan cakupan data dari role, mengikuti pemeriksaan checkRole() aplikasi Laravel:
 * superadmin/admin_pp/tasykil_pp = nasional, *_pw/*_pd/*_pc/*_pj = wilayah anggota itu sendiri,
 * selain itu hanya data pribadi. Bila punya beberapa role, yang paling luas dipakai.
 */
public final class CakupanResolver {

    public static final String PP = "PP";
    public static final String PW = "PW";
    public static final String PD = "PD";
    public static final String PC = "PC";
    public static final String PJ = "PJ";
    public static final String ANGGOTA = "ANGGOTA";

    /** Dari yang paling luas. */
    private static final List<String> URUTAN = List.of(PP, PW, PD, PC, PJ, ANGGOTA);

    /** Wilayah asal anggota yang login. */
    public record Asal(String npa, String pw, String namaPw, String pd, String namaPd,
                       String pc, String namaPc, String pj, String namaPj) {
    }

    private CakupanResolver() {
    }

    /** Apakah tingkat {@code a} lebih luas dari {@code b} (mis. PW lebih luas dari PC). */
    public static boolean lebihLuas(String a, String b) {
        return URUTAN.indexOf(a) < URUTAN.indexOf(b);
    }

    public static String tingkat(Collection<String> roles) {
        String hasil = ANGGOTA;
        for (String role : roles) {
            String t = tingkatRole(role);
            if (URUTAN.indexOf(t) < URUTAN.indexOf(hasil)) {
                hasil = t;
            }
        }
        return hasil;
    }

    public static String tingkatRole(String role) {
        if (role == null) {
            return ANGGOTA;
        }
        String r = role.toLowerCase();
        if (r.equals("superadmin") || r.endsWith("_pp")) {
            return PP;
        }
        if (r.endsWith("_pw")) {
            return PW;
        }
        if (r.endsWith("_pd")) {
            return PD;
        }
        if (r.endsWith("_pc")) {
            return PC;
        }
        if (r.endsWith("_pj")) {
            return PJ;
        }
        return ANGGOTA;
    }

    public static CakupanWilayah resolve(Collection<String> roles, Asal asal) {
        String t = tingkat(roles);
        CakupanWilayah.CakupanWilayahBuilder b = CakupanWilayah.builder().tingkat(t);
        switch (t) {
            case PW -> b.pw(asal.pw()).namaPw(asal.namaPw());
            case PD -> b.pw(asal.pw()).namaPw(asal.namaPw()).pd(asal.pd()).namaPd(asal.namaPd());
            case PC -> b.pw(asal.pw()).namaPw(asal.namaPw()).pd(asal.pd()).namaPd(asal.namaPd())
                    .pc(asal.pc()).namaPc(asal.namaPc());
            case PJ -> b.pw(asal.pw()).namaPw(asal.namaPw()).pd(asal.pd()).namaPd(asal.namaPd())
                    .pc(asal.pc()).namaPc(asal.namaPc()).pj(asal.pj()).namaPj(asal.namaPj());
            case ANGGOTA -> b.npa(asal.npa());
            default -> {
                // PP: tanpa batas wilayah
            }
        }
        return b.build();
    }
}

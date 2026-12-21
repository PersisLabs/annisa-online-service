package id.or.persis.pemudi.annisaservice.specification;

import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaFilter;
import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.service.auth.CakupanResolver;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * JPA Specification for Anggota entity filtering
 * <p>
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 10/10/25
 */
public class AnggotaSpecification {

    private static final char ESCAPE = '\\';

    private AnggotaSpecification() {
    }

    /** Anggota yang belum dihapus, disaring sesuai {@code filter}. */
    public static Specification<Anggota> aktif(AnggotaFilter filter) {
        AnggotaFilter f = filter == null ? AnggotaFilter.kosong() : filter;
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.isNull(root.get("deletedAt")));
            if (ada(f.npa())) {
                p.add(cb.like(root.get("npa"), escape(f.npa().trim()) + "%", ESCAPE));
            }
            if (ada(f.nama())) {
                p.add(mengandung(cb, root.get("nama"), f.nama()));
            }
            if (ada(f.email())) {
                p.add(mengandung(cb, root.get("email"), f.email()));
            }
            if (ada(f.noTelpon())) {
                p.add(cb.like(root.get("noTelpon"), "%" + escape(f.noTelpon().trim()) + "%", ESCAPE));
            }
            if (f.statusMerital() != null) {
                p.add(cb.equal(root.get("statusMerital"), f.statusMerital()));
            }
            if (f.golDarah() != null) {
                p.add(cb.equal(root.get("golDarah"), f.golDarah()));
            }
            if (f.statusAktif() != null) {
                p.add(cb.equal(root.get("statusAktif"), f.statusAktif()));
            }
            if (f.levelPkp() != null) {
                p.add(cb.equal(root.get("levelPkp"), f.levelPkp()));
            }
            if (f.jenisKeanggotaan() != null) {
                p.add(cb.equal(root.get("jenisKeanggotaan"), f.jenisKeanggotaan()));
            }
            if (ada(f.statusHer())) {
                p.add(cb.equal(root.get("statusHer"), f.statusHer().trim().toUpperCase(Locale.ROOT)));
            }
            if (ada(f.pw())) {
                p.add(cb.equal(root.get("pw").get("kdPw"), f.pw().trim()));
            }
            if (ada(f.pd())) {
                p.add(cb.equal(root.get("pd").get("kdPd"), f.pd().trim()));
            }
            if (ada(f.pc())) {
                p.add(cb.equal(root.get("pc").get("kdPc"), f.pc().trim()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    /** Anggota di tempat sampah, opsional dicari dari nama atau awalan NPA. */
    public static Specification<Anggota> terhapus(String cari) {
        return (root, query, cb) -> {
            Predicate dihapus = cb.isNotNull(root.get("deletedAt"));
            if (!ada(cari)) {
                return dihapus;
            }
            return cb.and(dihapus, cb.or(
                    mengandung(cb, root.get("nama"), cari),
                    cb.like(root.get("npa"), escape(cari.trim()) + "%", ESCAPE)));
        };
    }

    /**
     * Batasi ke cakupan wilayah pengguna. Kode cakupan yang kosong tidak mencakup apa pun,
     * sehingga admin wilayah yang datanya belum lengkap tidak melihat seluruh anggota.
     */
    public static Specification<Anggota> dalamCakupan(CakupanWilayah c) {
        return (root, query, cb) -> {
            String t = c == null || c.getTingkat() == null ? CakupanResolver.ANGGOTA : c.getTingkat();
            return switch (t) {
                case CakupanResolver.PP -> cb.conjunction();
                case CakupanResolver.PW -> sama(cb, root, "pw", "kdPw", c.getPw());
                case CakupanResolver.PD -> sama(cb, root, "pd", "kdPd", c.getPd());
                case CakupanResolver.PC -> sama(cb, root, "pc", "kdPc", c.getPc());
                case CakupanResolver.PJ -> ada(c.getPj())
                        ? cb.and(sama(cb, root, "pc", "kdPc", c.getPc()), cb.equal(root.get("pj"), c.getPj()))
                        : cb.disjunction();
                default -> c != null && ada(c.getNpa()) ? cb.equal(root.get("npa"), c.getNpa()) : cb.disjunction();
            };
        };
    }

    private static Predicate sama(CriteriaBuilder cb, Root<Anggota> root, String relasi, String kode, String nilai) {
        return ada(nilai) ? cb.equal(root.get(relasi).get(kode), nilai) : cb.disjunction();
    }

    private static Predicate mengandung(CriteriaBuilder cb, Expression<String> kolom, String nilai) {
        return cb.like(cb.lower(kolom), "%" + escape(nilai.trim().toLowerCase(Locale.ROOT)) + "%", ESCAPE);
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static boolean ada(String s) {
        return s != null && !s.isBlank();
    }
}

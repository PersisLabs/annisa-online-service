package id.or.persis.pemudi.annisaservice.specification;

import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.GolDarah;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.service.anggota.StatusMerital;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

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

    /**
     * Build dynamic specification based on filter parameters
     *
     * @param npa           Nomor Pokok Anggota (exact match)
     * @param nama          Member name (partial match, case-insensitive)
     * @param statusMerital Marital status
     * @param golDarah      Blood type
     * @param email         Email (partial match, case-insensitive)
     * @param noTelpon      Phone number (partial match)
     * @param statusAktif   Active status
     * @param levelPkp      PKP Level
     * @return Specification for filtering
     */
    public static Specification<Anggota> withFilters(
            String npa,
            String nama,
            StatusMerital statusMerital,
            GolDarah golDarah,
            String email,
            String noTelpon,
            StatusAktif statusAktif,
            Short levelPkp
    ) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Always filter out deleted records
            predicates.add(criteriaBuilder.isNull(root.get("deletedAt")));

            // Filter by NPA (exact match)
            if (npa != null && !npa.trim().isEmpty()) {
                predicates.add(criteriaBuilder.equal(root.get("npa"), npa.trim()));
            }

            // Filter by nama (partial match, case-insensitive)
            if (nama != null && !nama.trim().isEmpty()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("nama")),
                        "%" + nama.trim().toLowerCase() + "%"
                ));
            }

            // Filter by statusMerital
            if (statusMerital != null) {
                predicates.add(criteriaBuilder.equal(root.get("statusMerital"), statusMerital));
            }

            // Filter by golDarah
            if (golDarah != null) {
                predicates.add(criteriaBuilder.equal(root.get("golDarah"), golDarah));
            }

            // Filter by email (partial match, case-insensitive)
            if (email != null && !email.trim().isEmpty()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("email")),
                        "%" + email.trim().toLowerCase() + "%"
                ));
            }

            // Filter by noTelpon (partial match)
            if (noTelpon != null && !noTelpon.trim().isEmpty()) {
                predicates.add(criteriaBuilder.like(
                        root.get("noTelpon"),
                        "%" + noTelpon.trim() + "%"
                ));
            }

            // Filter by statusAktif
            if (statusAktif != null) {
                predicates.add(criteriaBuilder.equal(root.get("statusAktif"), statusAktif));
            }

            // Filter by levelPkp
            if (levelPkp != null) {
                predicates.add(criteriaBuilder.equal(root.get("levelPkp"), levelPkp));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}

package id.or.persis.pemudi.annisaservice.repository.anggota;

import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 12/04/21
 * Time: 21.32
 */
public interface AnggotaRepository extends JpaRepository<Anggota, String>, JpaSpecificationExecutor<Anggota> {

    Optional<Anggota> findByNpa(String npa);

    Optional<Anggota> findByNpaAndDeletedAtIsNull(String npa);

    Page<Anggota> findAllByDeletedAtIsNull(Pageable pageable);

    List<Anggota> findAllByDeletedAtIsNull();

    Long countByDeletedAtIsNull();

    /**
     * Find all anggota with all relationships eagerly loaded for Excel export
     * This method fetches PW, PD, PC, Provinsi, Kabupaten, Kecamatan, Desa, and JenjangPendidikan
     * to avoid lazy loading issues when generating Excel files
     */
    @Query("SELECT DISTINCT a FROM Anggota a " +
            "LEFT JOIN FETCH a.pw " +
            "LEFT JOIN FETCH a.pd " +
            "LEFT JOIN FETCH a.pc " +
            "LEFT JOIN FETCH a.provinsi " +
            "LEFT JOIN FETCH a.kabupaten " +
            "LEFT JOIN FETCH a.kecamatan " +
            "LEFT JOIN FETCH a.desa " +
            "LEFT JOIN FETCH a.jenjangPendidikan " +
            "WHERE a.deletedAt IS NULL")
    List<Anggota> findAllWithRelationshipsForExport();
}
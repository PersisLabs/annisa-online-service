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

    /** Jumlah anggota aktif per kode PW/PD/PC: [kode, jumlah]. */
    @Query("select a.pw.kdPw, count(a) from Anggota a where a.deletedAt is null and a.pw is not null group by a.pw.kdPw")
    List<Object[]> hitungAktifPerPw();

    @Query("select a.pd.kdPd, count(a) from Anggota a where a.deletedAt is null and a.pd is not null group by a.pd.kdPd")
    List<Object[]> hitungAktifPerPd();

    @Query("select a.pc.kdPc, count(a) from Anggota a where a.deletedAt is null and a.pc is not null group by a.pc.kdPc")
    List<Object[]> hitungAktifPerPc();

    /** Semua anggota (termasuk yang di tempat sampah) yang masih merujuk pimpinan ini lewat FK. */
    long countByPwKdPw(String kdPw);

    long countByPdKdPd(String kdPd);

    long countByPcKdPc(String kdPc);
}

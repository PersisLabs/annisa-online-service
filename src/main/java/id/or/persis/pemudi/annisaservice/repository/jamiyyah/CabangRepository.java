package id.or.persis.pemudi.annisaservice.repository.jamiyyah;

import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Cabang;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 11.21
 */
public interface CabangRepository extends JpaRepository<Cabang, String> {
    Optional<Cabang> findBykdPc(String kd);

    Page<Cabang> findAll(Pageable pageable);

    long countByKdPd(String kdPd);
}

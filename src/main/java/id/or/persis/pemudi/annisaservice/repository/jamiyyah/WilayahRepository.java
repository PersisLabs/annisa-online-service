package id.or.persis.pemudi.annisaservice.repository.jamiyyah;

import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Wilayah;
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
 * Time: 11.19
 */
public interface WilayahRepository extends JpaRepository<Wilayah, String> {
    Optional<Wilayah> findByKdPw(String id);

    Page<Wilayah> findAll(Pageable pageable);
}

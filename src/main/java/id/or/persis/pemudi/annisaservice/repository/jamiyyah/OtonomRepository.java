package id.or.persis.pemudi.annisaservice.repository.jamiyyah;

import java.util.Optional;
import java.util.List;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Otonom;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 12/04/21
 * Time: 21.57
 */
public interface OtonomRepository extends JpaRepository<Otonom, Integer> {

    List<Otonom> findAllByDeletedFalseOrderByIdOtonomAsc();

    Optional<Otonom> findByIdOtonomAndDeletedFalse(int idOtonom);

    boolean existsByNamaOtonomIgnoreCaseAndDeletedFalse(String namaOtonom);
}

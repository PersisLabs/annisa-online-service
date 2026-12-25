package id.or.persis.pemudi.annisaservice.repository.user;

import id.or.persis.pemudi.annisaservice.entity.anggota.Login;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 12.16
 */
public interface LoginRepository extends JpaRepository<Login, String> {
    Optional<Login> findByAnggotaNpa(String npa);

    /** Login dengan Google: email akun (tanpa membedakan huruf besar/kecil). */
    List<Login> findByEmailIgnoreCase(String email);
}
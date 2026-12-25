package id.or.persis.pemudi.annisaservice.repository.user;

import id.or.persis.pemudi.annisaservice.entity.anggota.Login;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    /**
     * Login dengan Google: akun yang email login-nya atau email data anggotanya sama (tanpa membedakan huruf
     * besar/kecil). Email di form anggota sering berbeda dari email login lama, jadi keduanya dicocokkan.
     */
    @Query("select distinct l from Login l join l.anggota a where lower(l.email) = lower(:email) or lower(a.email) = lower(:email)")
    List<Login> cariUntukGoogle(@Param("email") String email);
}
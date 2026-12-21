package id.or.persis.pemudi.annisaservice.repository.jamiyyah;

import id.or.persis.pemudi.annisaservice.dto.master.OpsiDto;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Provinsi;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 11.13
 */
public interface ProvinsiRepository extends JpaRepository<Provinsi, String> {

    @Query("select new id.or.persis.pemudi.annisaservice.dto.master.OpsiDto(p.id, p.namaProvinsi) from Provinsi p order by p.namaProvinsi")
    List<OpsiDto> opsi();
}

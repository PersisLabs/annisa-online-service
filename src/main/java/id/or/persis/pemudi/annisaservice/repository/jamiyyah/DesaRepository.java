package id.or.persis.pemudi.annisaservice.repository.jamiyyah;

import id.or.persis.pemudi.annisaservice.dto.master.OpsiDto;
import java.util.List;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Desa;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 11.15
 */
public interface DesaRepository extends JpaRepository<Desa, String> {

    @Query("select new id.or.persis.pemudi.annisaservice.dto.master.OpsiDto(d.id, d.nama) from Desa d where d.kecamatan.id = :kecamatanId order by d.nama")
    List<OpsiDto> opsiByKecamatan(@Param("kecamatanId") String kecamatanId);
}

package id.or.persis.pemudi.annisaservice.repository.jamiyyah;

import id.or.persis.pemudi.annisaservice.dto.master.OpsiDto;
import java.util.List;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Kecamatan;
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
public interface KecamatanRepository extends JpaRepository<Kecamatan, String> {

    @Query("select new id.or.persis.pemudi.annisaservice.dto.master.OpsiDto(k.id, k.nama) from Kecamatan k where k.kabupaten.id = :kabupatenId order by k.nama")
    List<OpsiDto> opsiByKabupaten(@Param("kabupatenId") String kabupatenId);
}

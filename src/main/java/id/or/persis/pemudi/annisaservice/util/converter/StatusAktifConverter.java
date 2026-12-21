package id.or.persis.pemudi.annisaservice.util.converter;

import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import jakarta.persistence.Converter;


/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 21/12/26
 * Time: 09.06
 */
/** Produksi: ACTIVE, NON ACTIVE, TIDAK HEREGISTRASI, MUTASI, MENINGGAL; skema lama juga NON-ACTIVE, MUTASI KE PERSISTRI, MENGUNDURKAN DIRI. */
@Converter
public class StatusAktifConverter extends DbEnumConverter<StatusAktif> {

    public StatusAktifConverter() {
        super(StatusAktif.class, DbEnumConverter::spaced);
    }
}

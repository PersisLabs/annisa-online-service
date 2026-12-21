package id.or.persis.pemudi.annisaservice.util.converter;

import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.Hubungan;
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
/** Produksi: Ayah, Ibu, Istri, Suami, Anak. */
@Converter
public class HubunganConverter extends DbEnumConverter<Hubungan> {

    public HubunganConverter() {
        super(Hubungan.class, DbEnumConverter::titled);
    }
}

package id.or.persis.pemudi.annisaservice.util.converter;

import id.or.persis.pemudi.annisaservice.service.anggota.StatusMerital;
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
/** Produksi: SINGLE, MENIKAH, DUDA (nilai kosong dibaca null). */
@Converter
public class StatusMeritalConverter extends DbEnumConverter<StatusMerital> {

    public StatusMeritalConverter() {
        super(StatusMerital.class, Enum::name);
    }
}

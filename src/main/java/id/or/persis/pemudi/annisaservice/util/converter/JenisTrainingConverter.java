package id.or.persis.pemudi.annisaservice.util.converter;

import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.JenisTraining;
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
/** Produksi: Training Pemuda, Training Luar Pemuda. */
@Converter
public class JenisTrainingConverter extends DbEnumConverter<JenisTraining> {

    public JenisTrainingConverter() {
        super(JenisTraining.class, DbEnumConverter::titled);
    }
}

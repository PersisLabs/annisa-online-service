package id.or.persis.pemudi.annisaservice.util.converter;

import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.GolDarah;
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
/** Produksi (varchar): A, B, AB, O, juga AB+, B+, nilai berspasi, dan - (dibaca null). */
@Converter
public class GolDarahConverter extends DbEnumConverter<GolDarah> {

    public GolDarahConverter() {
        super(GolDarah.class, g -> g == GolDarah.TIDAK_TAHU ? "-" : g.name());
    }

    /** "-" berarti Tidak tahu (bukan kosong). */
    @Override
    public GolDarah convertToEntityAttribute(String dbData) {
        return dbData != null && "-".equals(dbData.trim()) ? GolDarah.TIDAK_TAHU : super.convertToEntityAttribute(dbData);
    }
}

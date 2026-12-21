package id.or.persis.pemudi.annisaservice.util.converter;

import id.or.persis.pemudi.annisaservice.service.anggota.JenisKeanggotaan;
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
/** Produksi: BIASA, TERSIAR, KEHORMATAN. */
@Converter
public class JenisKeanggotaanConverter extends DbEnumConverter<JenisKeanggotaan> {

    public JenisKeanggotaanConverter() {
        super(JenisKeanggotaan.class, Enum::name);
    }
}

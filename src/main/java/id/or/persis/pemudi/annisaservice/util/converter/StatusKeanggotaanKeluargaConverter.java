package id.or.persis.pemudi.annisaservice.util.converter;

import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.Status;
import jakarta.persistence.Converter;

import java.util.Map;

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
/** Produksi dan Flyway: Anggota, Bukan Anggota. */
@Converter
public class StatusKeanggotaanKeluargaConverter extends DbEnumConverter<Status> {

    public StatusKeanggotaanKeluargaConverter() {
        super(Status.class, s -> s == Status.ANGGOTA ? "Anggota" : "Bukan Anggota", Map.of("NON ANGGOTA", Status.NON_ANGGOTA));
    }
}

package id.or.persis.pemudi.annisaservice.service.berkas;

import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.monografi.MonografiService;
import id.or.persis.pemudi.annisaservice.service.monografi.TingkatMonografi;
import id.or.persis.pemudi.annisaservice.service.performa.PerformaService;
import id.or.persis.pemudi.annisaservice.service.performa.TingkatPerforma;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 25/12/26
 * Time: 04.54
 */

/** Foto monografi & indeks performa jam'iyyah dari bucket privat; foto kosong / bawaan → 404 (FE memakai foto bawaan). */
@Service
@RequiredArgsConstructor
public class FotoJamiyyahService {

    private final MonografiService monografiService;
    private final PerformaService performaService;
    private final StorageService storage;

    public BerkasS3.Unduhan monografi(Jwt jwt, TingkatMonografi t, long id) {
        return unduh(monografiService.kunciFoto(jwt, t, id));
    }

    public BerkasS3.Unduhan performa(Jwt jwt, TingkatPerforma t, long id) {
        return unduh(performaService.kunciFoto(jwt, t, id));
    }

    BerkasS3.Unduhan unduh(String kunci) {
        if (kunci == null) {
            throw BerkasS3.tidakAda();
        }
        String tipe = BerkasS3.tipeKonten(kunci);
        return new BerkasS3.Unduhan(kunci.substring(kunci.lastIndexOf('/') + 1), tipe.startsWith("image/") ? tipe : "image/jpeg",
                BerkasS3.ambil(storage, kunci));
    }
}

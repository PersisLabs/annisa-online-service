package id.or.persis.pemudi.annisaservice.service.caang;

import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.berkas.BerkasS3;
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
 * Time: 04.13
 */

/** Foto calon anggota / pra ma'ruf dari bucket privat; foto kosong atau bawaan → 404 (FE memakai foto bawaan). */
@Service
@RequiredArgsConstructor
public class FotoCalonService {

    private final CaangService caangService;
    private final StorageService storage;

    public BerkasS3.Unduhan foto(Jwt jwt, JenisCalon j, long id) {
        String kunci = caangService.kunciFoto(jwt, j, id);
        if (kunci == null) {
            throw BerkasS3.tidakAda();
        }
        byte[] isi = BerkasS3.ambil(storage, kunci);
        String tipe = BerkasS3.tipeKonten(kunci);
        return new BerkasS3.Unduhan(kunci.substring(kunci.lastIndexOf('/') + 1),
                tipe.startsWith("image/") ? tipe : "image/jpeg", isi);
    }
}

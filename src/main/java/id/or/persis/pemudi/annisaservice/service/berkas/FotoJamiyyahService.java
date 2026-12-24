package id.or.persis.pemudi.annisaservice.service.berkas;

import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
import id.or.persis.pemudi.annisaservice.service.monografi.MonografiService;
import id.or.persis.pemudi.annisaservice.service.monografi.TingkatMonografi;
import id.or.persis.pemudi.annisaservice.service.performa.PerformaService;
import id.or.persis.pemudi.annisaservice.service.performa.TingkatPerforma;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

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
@Slf4j
@Service
@RequiredArgsConstructor
public class FotoJamiyyahService {

    private final MonografiService monografiService;
    private final PerformaService performaService;
    private final StorageService storage;

    static final long MAKS_SK = 5L * 1024 * 1024;

    public BerkasS3.Unduhan monografi(Jwt jwt, TingkatMonografi t, long id) {
        return unduh(monografiService.kunciFoto(jwt, t, id));
    }

    public BerkasS3.Unduhan performa(Jwt jwt, TingkatPerforma t, long id) {
        return unduh(performaService.kunciFoto(jwt, t, id));
    }

    /** Ganti foto monografi; mengembalikan nama berkas baru. */
    public String unggahMonografi(Jwt jwt, TingkatMonografi t, long id, MultipartFile file) {
        byte[] isi = olah(file);
        TujuanFoto tujuan = monografiService.tujuanFoto(jwt, t, id);
        String nama = simpan(tujuan, isi);
        monografiService.simpanFoto(jwt, t, id, nama);
        hapusLama(tujuan, nama);
        return nama;
    }

    /** Unggah / ganti SK monografi (PDF ≤ 5 MB) ke images/monografi/{tingkat}/sk/; mengembalikan nama berkas baru. */
    public String unggahSkMonografi(Jwt jwt, TingkatMonografi t, long id, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "SK_WAJIB", "Pilih berkas SK (PDF).");
        }
        if (file.getSize() > MAKS_SK) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "SK_TERLALU_BESAR", "Ukuran SK maksimal 5 MB.");
        }
        byte[] isi;
        try {
            isi = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "SK_TIDAK_VALID", "Berkas SK tidak dapat dibaca.");
        }
        if (isi.length < 4 || isi[0] != '%' || isi[1] != 'P' || isi[2] != 'D' || isi[3] != 'F') {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "SK_TIDAK_VALID", "Berkas SK harus berupa PDF.");
        }
        TujuanFoto tujuan = monografiService.tujuanSk(jwt, t, id);
        String nama = namaSk(tujuan.dasarNama(), LocalDateTime.now());
        BerkasS3.simpan(storage, tujuan.folder() + nama, isi, "application/pdf");
        monografiService.simpanSk(jwt, t, id, nama);
        hapusLama(tujuan, nama);
        return nama;
    }

    public BerkasS3.Unduhan skMonografi(Jwt jwt, TingkatMonografi t, long id) {
        String kunci = monografiService.kunciSk(jwt, t, id);
        if (kunci == null) {
            throw BerkasS3.tidakAda();
        }
        return new BerkasS3.Unduhan(kunci.substring(kunci.lastIndexOf('/') + 1), BerkasS3.tipeKonten(kunci), BerkasS3.ambil(storage, kunci));
    }

    /** {@code SK_<dasar>_<ddMMyyyy_HHmmss>.pdf} seperti Laravel. */
    static String namaSk(String dasar, LocalDateTime waktu) {
        String foto = namaBerkas(dasar, waktu);
        return "SK_" + foto.substring(0, foto.length() - ".jpg".length()) + ".pdf";
    }

    /** Ganti foto indeks performa; mengembalikan nama berkas baru. */
    public String unggahPerforma(Jwt jwt, TingkatPerforma t, long id, MultipartFile file) {
        byte[] isi = olah(file);
        TujuanFoto tujuan = performaService.tujuanFoto(jwt, t, id);
        String nama = simpan(tujuan, isi);
        performaService.simpanFoto(jwt, t, id, nama);
        hapusLama(tujuan, nama);
        return nama;
    }

    static byte[] olah(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "FOTO_WAJIB", "Foto wajib dipilih.");
        }
        if (file.getSize() > FotoProfil.MAKS_BYTE) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "FOTO_TERLALU_BESAR", "Ukuran foto maksimal 8 MB.");
        }
        try {
            return FotoProfil.perkecil(file.getBytes());
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "FOTO_TIDAK_VALID", "Foto tidak dapat dibaca. Gunakan JPG atau PNG.");
        }
    }

    private String simpan(TujuanFoto tujuan, byte[] isi) {
        String nama = namaBerkas(tujuan.dasarNama(), LocalDateTime.now());
        BerkasS3.simpan(storage, tujuan.folder() + nama, isi, "image/jpeg");
        return nama;
    }

    /** {@code <dasar>_<ddMMyyyy_HHmmss>.jpg} seperti Laravel; karakter selain huruf/angka/spasi/._- dibuang. */
    static String namaBerkas(String dasar, LocalDateTime waktu) {
        String bersih = dasar == null ? "" : dasar.replaceAll("[^\\p{L}\\p{N} ._-]", "").replaceAll("\\s+", " ").trim();
        if (bersih.length() > 60) {
            bersih = bersih.substring(0, 60).trim();
        }
        return (bersih.isEmpty() ? "foto" : bersih) + "_" + waktu.format(DateTimeFormatter.ofPattern("ddMMyyyy_HHmmss")) + ".jpg";
    }

    /** Hapus foto lama setelah foto baru terpakai; kegagalan hanya dicatat. */
    private void hapusLama(TujuanFoto tujuan, String baru) {
        String lama = tujuan.kunciLama();
        if (lama == null || lama.equals(tujuan.folder() + baru)) {
            return;
        }
        try {
            BerkasS3.hapus(storage, lama);
        } catch (BusinessException e) {
            log.warn("Foto lama {} gagal dihapus: {}", lama, e.getMessage());
        }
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

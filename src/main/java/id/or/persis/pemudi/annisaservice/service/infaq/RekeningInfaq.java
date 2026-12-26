package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.dto.infaq.RekeningInfaqDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 15.23
 */
/**
 * Satu rekening PP Pemudi PERSIS untuk semua pembayaran infaq. Nilainya dari variabel GitHub environment
 * (INFAQ_REKENING_BANK, INFAQ_REKENING_NOMOR, INFAQ_REKENING_NAMA), bukan dari repo.
 */
@Component
public class RekeningInfaq {

    private final RekeningInfaqDto rekening;

    public RekeningInfaq(@Value("${annisa.infaq.rekening.bank:}") String bank,
                         @Value("${annisa.infaq.rekening.nomor:}") String nomor,
                         @Value("${annisa.infaq.rekening.atas-nama:}") String atasNama) {
        String b = bersih(bank);
        String n = bersih(nomor);
        String a = bersih(atasNama);
        boolean lengkap = b != null && n != null && a != null;
        this.rekening = lengkap ? new RekeningInfaqDto(true, b, n, a) : new RekeningInfaqDto(false, null, null, null);
    }

    public RekeningInfaqDto rekening() {
        return rekening;
    }

    private static String bersih(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}

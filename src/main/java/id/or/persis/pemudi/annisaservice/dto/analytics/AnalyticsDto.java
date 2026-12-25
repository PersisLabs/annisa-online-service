package id.or.persis.pemudi.annisaservice.dto.analytics;

import java.util.List;
import java.util.Map;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 25/12/26
 * Time: 07.33
 */

/**
 * Ringkasan Google Analytics (GA4) untuk {@code hari} terakhir. Bila belum dikonfigurasi, {@code aktif=false} dan
 * daftar kosong. Baris laporan berupa map kolom → nilai (angka sebagai long).
 */
public record AnalyticsDto(boolean aktif, String pesan, int hari, String diperbarui,
                           long pengguna, long tayangan,
                           List<Map<String, Object>> harian,
                           List<Map<String, Object>> halaman,
                           List<Map<String, Object>> referrer,
                           List<Map<String, Object>> tipePengguna,
                           List<Map<String, Object>> browser) {

    public static AnalyticsDto nonaktif(int hari, String pesan) {
        return new AnalyticsDto(false, pesan, hari, null, 0, 0, List.of(), List.of(), List.of(), List.of(), List.of());
    }
}

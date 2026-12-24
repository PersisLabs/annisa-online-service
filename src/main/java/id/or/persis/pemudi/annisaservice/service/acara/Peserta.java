package id.or.persis.pemudi.annisaservice.service.acara;

import java.time.Instant;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.05
 */

/** Satu baris t_seminar_registrasi / t_talkshow_registrasi. */
public record Peserta(long id, String registrationId, String status, String statusAnggota, String npa, String nama,
                      String noHp, String email, String namaPc, Integer infaq, Instant checkedInAt, Instant dinaikkanAt,
                      String tokenBayar) {

    public boolean anggota() {
        return "anggota".equals(statusAnggota);
    }

    public static String labelStatusAnggota(String s) {
        return switch (s == null ? "" : s) {
            case "anggota" -> "Anggota Pemudi";
            case "simpatisan" -> "Simpatisan";
            case "otonom" -> "Otonom";
            case "bukan_anggota" -> "Bukan Anggota";
            default -> "Umum";
        };
    }

    public static String labelPendaftaran(String s) {
        return switch (s == null ? "" : s) {
            case "cadangan" -> "Cadangan";
            case "menunggu_bayar" -> "Menunggu Bayar";
            case "kedaluwarsa" -> "Kedaluwarsa";
            default -> "Terdaftar";
        };
    }
}

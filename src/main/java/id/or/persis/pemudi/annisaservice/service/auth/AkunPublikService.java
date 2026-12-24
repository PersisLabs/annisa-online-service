package id.or.persis.pemudi.annisaservice.service.auth;

import id.or.persis.pemudi.annisaservice.dto.auth.AkunPublikDto;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.regex.Pattern;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 19.23
 */

/**
 * Daftar akun, aktivasi, dan lupa kata sandi (port Auth\RegisterController & Auth\ForgotPasswordController).
 * Token acak 256-bit; yang disimpan hanya "sha256hex:kedaluwarsaEpoch" di t_login.activ_code / reset_password_token.
 */
@Slf4j
@Service
@Transactional
public class AkunPublikService {

    static final Duration UMUR_AKTIVASI = Duration.ofDays(7);
    static final Duration UMUR_RESET = Duration.ofMinutes(60);
    static final int ROLE_ANGGOTA = 1;
    static final String PESAN_SANDI = "Kata sandi minimal 8 karakter (maks. 72), mengandung huruf dan angka.";
    static final String PESAN_LUPA = "Jika NPA atau email tersebut terdaftar, tautan untuk membuat kata sandi baru telah dikirim ke email akun. "
            + "Tautan berlaku 60 menit. Periksa juga folder Spam.";
    private static final Pattern NPA = Pattern.compile("^[0-9]{2}\\.[0-9]{4}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final SecureRandom ACAK = new SecureRandom();

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final PenjagaPublik penjaga;
    private final MailService mail;
    private final Executor latar;
    private final String webUrl;

    public AkunPublikService(JdbcTemplate jdbc, PasswordEncoder encoder, PenjagaPublik penjaga, MailService mail,
                             @Qualifier("applicationTaskExecutor") Executor latar, @Value("${annisa.web-url:https://annisaonline.id}") String webUrl) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.penjaga = penjaga;
        this.mail = mail;
        this.latar = latar;
        this.webUrl = webUrl.replaceAll("/+$", "");
    }

    // ------------------------------------------------------------------ daftar & aktivasi

    @Transactional(readOnly = true)
    public AkunPublikDto.Anggota cekNpa(String npaMasuk, String ip) {
        penjaga.periksaCek(ip);
        String npa = npa(npaMasuk);
        Map<String, Object> a = anggota(npa);
        List<Map<String, Object>> login = jdbc.queryForList("select email_confirm from t_login where npa = ?", npa);
        if (!login.isEmpty() && ((Number) login.getFirst().get("email_confirm")).intValue() == 1) {
            throw new BusinessException(HttpStatus.CONFLICT, "SUDAH_PUNYA_AKUN", "NPA ini sudah punya akun. Silakan masuk atau gunakan lupa kata sandi.");
        }
        return new AkunPublikDto.Anggota(npa, teks(a.get("nama_lengkap")), samarkan(teks(a.get("email"))), !login.isEmpty());
    }

    public AkunPublikDto.Pesan daftar(AkunPublikDto.Daftar req, String ip) {
        if (req == null) {
            throw salah("Data pendaftaran wajib diisi.");
        }
        penjaga.periksaKirim(ip, req.captcha(), req.situs());
        String npa = npa(req.npa());
        penjaga.periksaKunci("daftar:" + npa, 5);
        sandi(req.password());
        Map<String, Object> a = anggota(npa);
        String email = teks(a.get("email")).strip();
        if (!EMAIL.matcher(email).matches()) {
            throw salah("Email ukhti belum tercatat di data anggota. Silakan hubungi admin PC untuk melengkapi email, lalu daftar kembali.");
        }
        String token = token();
        String simpan = simpanan(token, UMUR_AKTIVASI);
        String hash = encoder.encode(req.password());
        List<Map<String, Object>> login = jdbc.queryForList("select id_login, email_confirm from t_login where npa = ? for update", npa);
        if (login.isEmpty()) {
            String id = UUID.randomUUID().toString().replace("-", "");
            jdbc.update("insert into t_login (id_login, npa, username, email, password, activ_code, email_confirm, status_aktif, created_at, updated_at) "
                    + "values (?, ?, ?, ?, ?, ?, 0, 1, now(), now())", id, npa, npa, email, hash, simpan);
            jdbc.update("insert into t_role_user (role_id, user_id) values (?, ?)", ROLE_ANGGOTA, id);
            log.info("Akun NPA {} dibuat, menunggu aktivasi", npa);
        } else if (((Number) login.getFirst().get("email_confirm")).intValue() == 1) {
            throw new BusinessException(HttpStatus.CONFLICT, "SUDAH_PUNYA_AKUN", "NPA ini sudah punya akun. Silakan masuk atau gunakan lupa kata sandi.");
        } else {
            // Belum aktif: perbarui kata sandi & kirim tautan baru (tautan lama tidak berlaku lagi).
            jdbc.update("update t_login set password = ?, activ_code = ?, email = ?, updated_at = now() where id_login = ?", hash, simpan, email,
                    login.getFirst().get("id_login"));
            log.info("Tautan aktivasi NPA {} dikirim ulang", npa);
        }
        String nama = teks(a.get("nama_lengkap"));
        kirimSetelahCommit(email, "Aktivasi Akun Annisa Online", surelAktivasi(nama, npa, webUrl + "/activation/" + token));
        return new AkunPublikDto.Pesan("Alhamdulillah, akun berhasil dibuat. Tautan aktivasi telah dikirim ke email " + samarkan(email)
                + ". Silakan buka tautan itu (berlaku 7 hari, periksa juga folder Spam), lalu masuk dengan NPA " + npa + ".");
    }

    public AkunPublikDto.Akun aktivasi(String token, String ip) {
        penjaga.periksaCek(ip);
        Map<String, Object> l = cariToken("activ_code", token, "Tautan aktivasi tidak valid atau sudah dipakai.");
        if (kedaluwarsa(teks(l.get("activ_code")))) {
            throw new BusinessException(HttpStatus.GONE, "KEDALUWARSA", "Tautan aktivasi sudah kedaluwarsa. Silakan daftar ulang untuk mendapatkan tautan baru.");
        }
        jdbc.update("update t_login set email_confirm = 1, activ_code = '', updated_at = now() where id_login = ?", l.get("id_login"));
        log.info("Akun NPA {} diaktivasi", l.get("npa"));
        return new AkunPublikDto.Akun(teks(l.get("npa")), teks(l.get("nama_lengkap")));
    }

    // ------------------------------------------------------------------ lupa kata sandi

    /** Selalu menjawab sama, ada atau tidak akunnya. */
    public AkunPublikDto.Pesan lupa(AkunPublikDto.Lupa req, String ip) {
        if (req == null || req.identitas() == null || req.identitas().isBlank()) {
            throw salah("Masukkan NPA atau email akun.");
        }
        penjaga.periksaKirim(ip, req.captcha(), req.situs());
        String id = req.identitas().strip().toLowerCase(Locale.ROOT);
        if (id.length() > 191) {
            throw salah("NPA atau email terlalu panjang.");
        }
        penjaga.periksaKunci("lupa:" + id, 3);
        List<Map<String, Object>> akun = jdbc.queryForList("select l.id_login, l.npa, a.nama_lengkap, a.email from t_login l join t_anggota a on a.npa = l.npa "
                + "where l.status_aktif = 1 and (l.npa = ? or lower(a.email) = ?) limit 5", id, id);
        for (Map<String, Object> l : akun) {
            String email = teks(l.get("email")).strip();
            if (!EMAIL.matcher(email).matches()) {
                log.info("Reset kata sandi NPA {} dilewati: email anggota kosong", l.get("npa"));
                continue;
            }
            String token = token();
            jdbc.update("update t_login set reset_password_token = ?, updated_at = now() where id_login = ?", simpanan(token, UMUR_RESET), l.get("id_login"));
            kirimSetelahCommit(email, "Reset Akun Annisa Online", surelReset(teks(l.get("nama_lengkap")), teks(l.get("npa")), webUrl + "/password/reset/" + token));
            log.info("Tautan reset kata sandi NPA {} dikirim", l.get("npa"));
        }
        return new AkunPublikDto.Pesan(PESAN_LUPA);
    }

    @Transactional(readOnly = true)
    public AkunPublikDto.Akun cekReset(String token, String ip) {
        penjaga.periksaCek(ip);
        Map<String, Object> l = tokenResetBerlaku(token);
        return new AkunPublikDto.Akun(teks(l.get("npa")), teks(l.get("nama_lengkap")));
    }

    public AkunPublikDto.Pesan reset(AkunPublikDto.Reset req, String ip) {
        penjaga.periksaCek(ip);
        if (req == null) {
            throw salah("Data wajib diisi.");
        }
        sandi(req.password());
        Map<String, Object> l = tokenResetBerlaku(req.token());
        // Tautan sampai di email akun, jadi email dianggap terverifikasi.
        jdbc.update("update t_login set password = ?, reset_password_token = null, email_confirm = 1, "
                + "activ_code = case when email_confirm = 1 then activ_code else '' end, updated_at = now() where id_login = ?",
                encoder.encode(req.password()), l.get("id_login"));
        log.info("Kata sandi NPA {} direset lewat tautan email", l.get("npa"));
        return new AkunPublikDto.Pesan("Kata sandi berhasil diubah. Silakan masuk dengan kata sandi baru.");
    }

    // ------------------------------------------------------------------ bantuan

    private Map<String, Object> tokenResetBerlaku(String token) {
        Map<String, Object> l = cariToken("reset_password_token", token, "Tautan reset tidak valid atau sudah dipakai. Silakan minta tautan baru.");
        if (kedaluwarsa(teks(l.get("reset_password_token")))) {
            throw new BusinessException(HttpStatus.GONE, "KEDALUWARSA", "Tautan reset sudah kedaluwarsa. Silakan minta tautan baru.");
        }
        return l;
    }

    private Map<String, Object> cariToken(String kolom, String token, String pesan) {
        if (token == null || !token.matches("^[A-Za-z0-9_-]{43}$")) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TOKEN_TIDAK_VALID", pesan);
        }
        List<Map<String, Object>> l = jdbc.queryForList("select l.id_login, l.npa, l." + kolom + ", a.nama_lengkap from t_login l join t_anggota a on a.npa = l.npa "
                + "where l." + kolom + " like ?", sha256(token) + ":%");
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "TOKEN_TIDAK_VALID", pesan);
        }
        return l.getFirst();
    }

    static String token() {
        byte[] b = new byte[32];
        ACAK.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    static String simpanan(String token, Duration umur) {
        return sha256(token) + ":" + Instant.now().plus(umur).getEpochSecond();
    }

    static boolean kedaluwarsa(String simpanan) {
        int i = simpanan == null ? -1 : simpanan.lastIndexOf(':');
        if (i < 0) {
            return true;
        }
        try {
            return Instant.now().getEpochSecond() > Long.parseLong(simpanan.substring(i + 1));
        } catch (NumberFormatException e) {
            return true;
        }
    }

    static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static void sandi(String p) {
        if (p == null || p.length() < 8 || p.length() > 72 || !p.matches(".*[A-Za-z].*") || !p.matches(".*[0-9].*")) {
            throw salah(PESAN_SANDI);
        }
    }

    static String samarkan(String email) {
        if (email == null || !email.contains("@")) {
            return null;
        }
        int at = email.indexOf('@');
        return email.charAt(0) + "***" + email.substring(at);
    }

    private static String npa(String s) {
        String n = s == null ? "" : s.strip();
        if (!NPA.matcher(n).matches()) {
            throw salah("Format NPA: 2 digit, titik, 4 digit (mis. 04.0001).");
        }
        return n;
    }

    private Map<String, Object> anggota(String npa) {
        List<Map<String, Object>> l = jdbc.queryForList("select npa, nama_lengkap, email from t_anggota where npa = ?", npa);
        if (l.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "NPA_TIDAK_ADA", "Data ukhti belum terdaftar. Silakan hubungi Ketua PC ukhti.");
        }
        return l.getFirst();
    }

    private void kirimSetelahCommit(String ke, String judul, String html) {
        Runnable kirim = () -> latar.execute(() -> {
            try {
                mail.sendHtmlEmail(ke, judul, html);
            } catch (RuntimeException e) {
                log.warn("Email \"{}\" gagal dikirim: {}", judul, e.getMessage());
            }
        });
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    kirim.run();
                }
            });
        } else {
            kirim.run();
        }
    }

    static String surelAktivasi(String nama, String npa, String tautan) {
        return surel("Aktivasi Akun Annisa Online", nama,
                "Akun Annisa Online untuk NPA <b>" + HtmlUtils.htmlEscape(npa) + "</b> sudah dibuat. Tekan tombol di bawah untuk mengaktifkan akun "
                        + "(berlaku 7 hari), lalu masuk dengan NPA dan kata sandi yang ukhti buat.",
                "Aktifkan Akun", tautan, "Abaikan email ini bila ukhti tidak merasa mendaftar.");
    }

    static String surelReset(String nama, String npa, String tautan) {
        return surel("Reset Akun Annisa Online", nama,
                "Kami menerima permintaan membuat kata sandi baru untuk akun NPA <b>" + HtmlUtils.htmlEscape(npa) + "</b>. Tautan berlaku 60 menit dan hanya bisa dipakai sekali.",
                "Buat Kata Sandi Baru", tautan, "Abaikan email ini bila ukhti tidak meminta reset; kata sandi lama tetap berlaku.");
    }

    private static String surel(String judul, String nama, String isi, String tombol, String tautan, String catatan) {
        String t = HtmlUtils.htmlEscape(tautan);
        return "<div style=\"font-family:Arial,sans-serif;max-width:560px;margin:auto;color:#1f2430\">"
                + "<h2 style=\"color:#ea267e\">" + judul + "</h2>"
                + "<p>Assalamu'alaikum, ukhti <b>" + HtmlUtils.htmlEscape(nama) + "</b>.</p>"
                + "<p>" + isi + "</p>"
                + "<p style=\"margin:28px 0\"><a href=\"" + t + "\" style=\"background:#ea267e;color:#fff;padding:12px 22px;border-radius:999px;"
                + "text-decoration:none;font-weight:bold\">" + tombol + "</a></p>"
                + "<p style=\"font-size:13px;color:#6b7280\">Bila tombol tidak berfungsi, salin tautan ini ke peramban:<br>" + t + "</p>"
                + "<p style=\"font-size:13px;color:#6b7280\">" + catatan + "</p>"
                + "<p>Wassalamu'alaikum,<br>CS Annisa Online</p></div>";
    }

    private static String teks(Object o) {
        return o == null ? "" : o.toString();
    }

    private static BusinessException salah(String pesan) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "DATA_TIDAK_VALID", pesan);
    }
}

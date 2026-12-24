package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.service.acara.NotifikasiAcara;
import id.or.persis.pemudi.annisaservice.service.ajuan.AjuanService;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 07.50
 */

/** Email & WhatsApp pendaftaran Muktamar XIII (teks dari SendWhatsAppMuktamar13*). Email memakai isi WhatsApp yang diubah ke HTML. */
@Slf4j
@Service
public class NotifikasiMuktamar13 {

    private static final String PEMBUKA = "_Bismillahirrahmanirrahim_\n_Assalamu'alaikum warahmatullahi wabarakatuh_\n\n";
    private static final String PENUTUP = "\nInformasi selanjutnya akan kami sampaikan melalui WhatsApp dan email ini.\n\n_Jazakumullahu khairan katsiran._\n\n"
            + "*Admin PP Pemudi PERSIS*\nخَيْرُمَتَاعِ الدُّنْيَا الْمَرْاءَةُ الصَّالِحَةُ\n_\"Khairu mata'i ad-dunya al-mar'atush-shalihah\"_";

    private final MailService mail;
    private final WhatsAppService wa;
    private final TiketMuktamar13 tiket;
    private final String waktu;
    private final String tempat;
    private final String grupWa;
    private final String webUrl;

    public NotifikasiMuktamar13(MailService mail, WhatsAppService wa, TiketMuktamar13 tiket,
                                @Value("${annisa.muktamar13.waktu:}") String waktu, @Value("${annisa.muktamar13.tempat:}") String tempat,
                                @Value("${annisa.muktamar13.grup-wa:}") String grupWa,
                                @Value("${annisa.web-url:https://annisaonline.id}") String webUrl) {
        this.mail = mail;
        this.wa = wa;
        this.tiket = tiket;
        this.waktu = waktu;
        this.tempat = tempat;
        this.grupWa = grupWa;
        this.webUrl = webUrl.replaceAll("/+$", "");
    }

    /** Data peserta/peninjau untuk notifikasi. labelStatus: Peserta / Peninjau. */
    public record Utusan(String kode, String nama, String npa, String labelStatus, String labelKomisi, String labelUtusan, String pc, String pd,
                         String pw, String noHp, String email) {
    }

    /**
     * Pendaftaran (komisiLama null; name tag dilampirkan di email) atau perubahan komisi (komisiLama = label komisi sebelumnya)
     * peserta/peninjau (teks dari SendWhatsAppMuktamar13Peserta & email muktamar13_peserta).
     */
    public void utusan(Utusan p, String komisiLama, byte[] kartu) {
        String label = p.labelStatus();
        String kecil = label.toLowerCase(java.util.Locale.ROOT);
        boolean ubah = komisiLama != null;
        StringBuilder isi = new StringBuilder(ubah
                ? "Pilihan komisi anti sebagai " + kecil + " Muktamar XIII Pemudi PERSIS telah diperbarui.\n\n"
                : "Alhamdulillah, anti telah terdaftar sebagai " + kecil + " Muktamar XIII Pemudi PERSIS.\n\n");
        baris(isi, "🆔 *NPA:* ", p.npa());
        if (ubah) {
            isi.append("📋 *Komisi sebelumnya:* ").append(komisiLama).append('\n').append("✅ *Komisi sekarang:* ").append(p.labelKomisi()).append('\n');
        } else {
            isi.append("📋 *Komisi:* ").append(p.labelKomisi()).append('\n');
        }
        baris(isi, "🏛️ *Utusan:* ", p.labelUtusan());
        baris(isi, "📍 *PC:* ", p.pc());
        baris(isi, "📍 *PD:* ", p.pd());
        baris(isi, "📍 *PW:* ", p.pw());
        isi.append("\n🗓️ *Waktu:* ").append(waktu).append("\n🏨 *Tempat:* ").append(tempat).append('\n');
        if (!ubah) {
            isi.append("\n🪪 *Kartu ").append(kecil).append(" & QR code check-in:*\n").append(tiket.urlTiket(p.kode()))
                    .append("\n_Tunjukkan QR code di kartu tersebut kepada panitia saat check-in di hari H._\n");
            if (ada(grupWa)) {
                isi.append("\n👥 *Silakan bergabung ke grup WhatsApp peserta Muktamar XIII:*\n").append(grupWa).append('\n');
            }
        }
        String judul = (ubah ? "Perubahan Komisi " : "Pendaftaran ") + label + " Muktamar XIII Pemudi PERSIS";
        if (ada(p.email())) {
            try {
                String html = "<p>Yth. <b>" + HtmlUtils.htmlEscape(p.nama()) + "</b>,</p>" + NotifikasiAcara.keHtml(isi.toString())
                        + (ubah || kartu == null ? "" : "<p>Name tag (PDF, cetak bolak-balik ukuran 5 × 8,5 cm) terlampir di email ini.</p>")
                        + "<p>Informasi selanjutnya akan kami sampaikan melalui WhatsApp dan email ini.</p>"
                        + "<p>Jazakumullahu khairan katsiran.<br><b>Admin PP Pemudi PERSIS</b></p>";
                if (ubah || kartu == null) {
                    mail.sendHtmlEmail(p.email().trim(), judul, AjuanService.bingkai(html));
                } else {
                    mail.sendHtmlEmailWithAttachment(p.email().trim(), judul, AjuanService.bingkai(html),
                            "kartu-" + kecil + "-muktamar13-" + p.kode() + ".pdf", kartu, "application/pdf");
                }
            } catch (Exception e) {
                log.error("Email {} Muktamar XIII {} gagal: {}", kecil, p.kode(), e.getMessage());
            }
        }
        if (ada(p.noHp())) {
            try {
                wa.sendWelcomeNotification(p.noHp(), PEMBUKA + "🕌 *" + judul + "* 🕌\n\nYth. *" + p.nama() + "*,\n\n" + isi + PENUTUP);
            } catch (Exception e) {
                log.error("WhatsApp {} Muktamar XIII {} gagal: {}", kecil, p.kode(), e.getMessage());
            }
        }
    }

    /** Kirim ulang name tag lewat email; true bila terkirim. */
    public boolean nameTag(Utusan p, byte[] kartu) {
        String kecil = p.labelStatus().toLowerCase(java.util.Locale.ROOT);
        String html = "<p>Yth. <b>" + HtmlUtils.htmlEscape(p.nama()) + "</b>,</p>"
                + "<p>Bersama email ini kami kirimkan name tag (kartu " + kecil + ") Muktamar XIII Pemudi PERSIS anti. "
                + "Mohon dicetak bolak-balik dan dibawa saat hari H.</p>"
                + "<p>Status: " + HtmlUtils.htmlEscape(p.labelStatus()) + (ada(p.labelUtusan()) ? "<br>Utusan: " + HtmlUtils.htmlEscape(p.labelUtusan()) : "")
                + "<br>NPA: " + HtmlUtils.htmlEscape(teks(p.npa())) + "<br>Komisi: " + HtmlUtils.htmlEscape(p.labelKomisi()) + "</p>"
                + "<p>🗓️ " + HtmlUtils.htmlEscape(waktu) + "<br>📍 " + HtmlUtils.htmlEscape(tempat) + "</p>"
                + "<p>Kartu & QR code check-in: <a href=\"" + tiket.urlTiket(p.kode()) + "\">" + tiket.urlTiket(p.kode()) + "</a></p>"
                + "<p>Jazakumullahu khairan katsiran.<br><b>Admin PP Pemudi PERSIS</b></p>";
        try {
            mail.sendHtmlEmailWithAttachment(p.email().trim(), "Name Tag " + p.labelStatus() + " Muktamar XIII Pemudi PERSIS", AjuanService.bingkai(html),
                    "name-tag-muktamar13-" + p.kode() + ".pdf", kartu, "application/pdf");
            return true;
        } catch (Exception e) {
            log.error("Name tag Muktamar XIII {} gagal dikirim: {}", p.kode(), e.getMessage());
            return false;
        }
    }

    /** Pengingat memperbarui foto profil; ukuran null = belum ada foto. true bila terkirim. */
    public boolean pengingatFoto(Utusan p, int[] ukuran) {
        String kecil = p.labelStatus().toLowerCase(java.util.Locale.ROOT);
        String alasan = ukuran != null
                ? "Foto profil anti di Annisa Online saat ini hanya berukuran " + ukuran[0] + "×" + ukuran[1]
                + " piksel, terlalu kecil sehingga akan tampak buram saat name tag (kartu " + kecil + ") Muktamar XIII dicetak."
                : "Anti belum memasang foto profil di Annisa Online, sehingga name tag (kartu " + kecil + ") Muktamar XIII anti tercetak tanpa foto.";
        String html = "<p>Bismillahirrahmanirrahim,<br>Assalamu'alaikum warahmatullahi wabarakatuh,</p><p>Yth. <b>" + HtmlUtils.htmlEscape(p.nama())
                + "</b>.</p><p>" + alasan + "</p><p>Mohon perbarui foto profil sebelum Muktamar XIII (" + HtmlUtils.htmlEscape(waktu) + "):</p><ol>"
                + "<li>Login ke Annisa Online, lalu buka halaman Profil.</li>"
                + "<li>Ganti foto profil, atur potongannya, lalu simpan.</li>"
                + "<li>Gunakan foto langsung dari kamera ponsel (bukan screenshot atau foto kiriman WhatsApp), minimal 600×800 piksel, posisi tegak, "
                + "latar polos, wajah dan jilbab terlihat jelas.</li></ol>"
                + "<p><a href=\"" + webUrl + "/profil\" style=\"display:inline-block;background:#ea267e;color:#ffffff;font-weight:bold;padding:10px 20px;"
                + "border-radius:999px;text-decoration:none;\">Perbarui Foto Profil</a></p>"
                + (ada(p.kode()) ? "<p>Setelah foto diganti, name tag otomatis memakai foto baru. Anti bisa melihat dan mengunduhnya kembali di "
                + "<a href=\"" + tiket.urlTiket(p.kode()) + "\">halaman kartu " + kecil + "</a>.</p>" : "")
                + "<p>Jazakillahu khairan atas perhatiannya.<br>Wassalamu'alaikum warahmatullahi wabarakatuh.</p><p><b>Admin PP Pemudi PERSIS</b></p>";
        try {
            mail.sendHtmlEmail(p.email().trim(), "Mohon Perbarui Foto Profil untuk Name Tag Muktamar XIII Pemudi PERSIS", AjuanService.bingkai(html));
            return true;
        } catch (Exception e) {
            log.error("Pengingat foto Muktamar XIII {} gagal: {}", p.kode(), e.getMessage());
            return false;
        }
    }

    private static String teks(String s) {
        return s == null ? "-" : s;
    }

    public record Pendaftar(String kode, String nama, String kategori, String npa, String delegasi, String pc, String pd, String pw,
                            String noHp, String email) {
    }

    public void penggembira(Pendaftar p) {
        StringBuilder isi = new StringBuilder("Alhamdulillah, anti telah terdaftar sebagai penggembira Muktamar XIII Pemudi PERSIS.\n\n")
                .append("👤 *Kategori:* ").append(p.kategori()).append('\n');
        baris(isi, "🆔 *NPA:* ", p.npa());
        baris(isi, "📍 *PC:* ", p.pc());
        baris(isi, "📍 *PD:* ", p.pd());
        baris(isi, "📍 *PW:* ", p.pw());
        kirim(p, "Pendaftaran Penggembira Muktamar XIII Pemudi PERSIS", "Pendaftaran Penggembira Muktamar XIII Pemudi PERSIS", isi);
    }

    public void undangan(Pendaftar p) {
        StringBuilder isi = new StringBuilder("Alhamdulillah, pendaftaran Bapak/Ibu sebagai tamu undangan Muktamar XIII Pemudi PERSIS telah kami terima.\n\n")
                .append("👤 *Kategori:* ").append(p.kategori()).append('\n');
        baris(isi, "🆔 *NPA/NIAT:* ", p.npa());
        baris(isi, "🏛️ *Delegasi:* ", p.delegasi());
        kirim(p, "Pendaftaran Undangan Muktamar XIII Pemudi PERSIS", "Pendaftaran Undangan Muktamar XIII Pemudi PERSIS", isi);
    }

    /** labelNomor: NPA (Pemudi) atau NPA/NIAT (Non-Pemudi). E-tiket panitia juga memuat name tag. */
    public void panitia(Pendaftar p, String bagian, String labelNomor) {
        StringBuilder isi = new StringBuilder("Alhamdulillah, anti telah terdaftar sebagai panitia Muktamar XIII Pemudi PERSIS.\n\n")
                .append("👤 *Kategori:* ").append(p.kategori()).append('\n');
        baris(isi, "🧩 *Bagian:* ", bagian);
        baris(isi, "🆔 *" + labelNomor + ":* ", p.npa());
        baris(isi, "📍 *PC:* ", p.pc());
        baris(isi, "📍 *PD:* ", p.pd());
        baris(isi, "📍 *PW:* ", p.pw());
        kirim(p, "Pendaftaran Panitia Muktamar XIII Pemudi PERSIS", "Pendaftaran Panitia Muktamar XIII Pemudi PERSIS", isi,
                "E-Tiket, Name Tag & QR code check-in", false);
    }

    public void tasykilLhk(Pendaftar p, String lhk, String amanah) {
        StringBuilder isi = new StringBuilder("Alhamdulillah, anti telah terdaftar sebagai Tasykil LHK Muktamar XIII Pemudi PERSIS.\n\n")
                .append("👤 *Kategori:* ").append(p.kategori()).append('\n');
        baris(isi, "🆔 *NPA:* ", p.npa());
        baris(isi, "🏛️ *LHK:* ", lhk);
        baris(isi, "📌 *Amanah:* ", amanah);
        kirim(p, "Pendaftaran Tasykil LHK Muktamar XIII Pemudi PERSIS", "Pendaftaran Tasykil LHK Muktamar XIII Pemudi PERSIS", isi);
    }

    private void kirim(Pendaftar p, String subjek, String judul, StringBuilder isi) {
        kirim(p, subjek, judul, isi, "E-Tiket & QR code check-in", true);
    }

    private void kirim(Pendaftar p, String subjek, String judul, StringBuilder isi, String labelTiket, boolean tunjukkan) {
        isi.append("\n🗓️ *Waktu:* ").append(waktu).append("\n🏨 *Tempat:* ").append(tempat).append('\n')
                .append("\n🎫 *").append(labelTiket).append(":*\n").append(tiket.urlTiket(p.kode())).append('\n');
        if (tunjukkan) {
            isi.append("_Tunjukkan QR code tersebut kepada panitia saat check-in di hari H._\n");
        }
        if (ada(p.email())) {
            try {
                String html = "<p>Yth. <b>" + HtmlUtils.htmlEscape(p.nama()) + "</b>,</p>" + NotifikasiAcara.keHtml(isi.toString())
                        + "<p>Informasi selanjutnya akan kami sampaikan melalui WhatsApp dan email ini.</p>"
                        + "<p>Jazakumullahu khairan katsiran.<br><b>Admin PP Pemudi PERSIS</b></p>";
                mail.sendHtmlEmail(p.email().trim(), subjek, AjuanService.bingkai(html));
            } catch (Exception e) {
                log.error("Email Muktamar XIII {} gagal: {}", p.kode(), e.getMessage());
            }
        }
        if (ada(p.noHp())) {
            try {
                wa.sendWelcomeNotification(p.noHp(), PEMBUKA + "🕌 *" + judul + "* 🕌\n\nYth. *" + p.nama() + "*,\n\n" + isi + PENUTUP);
            } catch (Exception e) {
                log.error("WhatsApp Muktamar XIII {} gagal: {}", p.kode(), e.getMessage());
            }
        }
    }

    private static void baris(StringBuilder sb, String label, String nilai) {
        if (ada(nilai)) {
            sb.append(label).append(nilai).append('\n');
        }
    }

    private static boolean ada(String s) {
        return s != null && !s.isBlank();
    }
}

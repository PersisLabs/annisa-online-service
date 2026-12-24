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

    public NotifikasiMuktamar13(MailService mail, WhatsAppService wa, TiketMuktamar13 tiket,
                                @Value("${annisa.muktamar13.waktu:}") String waktu, @Value("${annisa.muktamar13.tempat:}") String tempat) {
        this.mail = mail;
        this.wa = wa;
        this.tiket = tiket;
        this.waktu = waktu;
        this.tempat = tempat;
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

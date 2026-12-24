package id.or.persis.pemudi.annisaservice.service.acara;

import id.or.persis.pemudi.annisaservice.service.ajuan.AjuanService;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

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

/** Email & WhatsApp acara: e-tiket, masuk daftar cadangan, kursi tersedia (dinaikkan), tenggat bayar terlewat. */
@Slf4j
@Service
public class NotifikasiAcara {

    public static final String FUNWALK = "funwalk";

    private static final String PENUTUP = "_Jazakumullahu khairan katsiran._\n\n*Admin PP Pemudi PERSIS*\n"
            + "خَيْرُمَتَاعِ الدُّنْيَا الْمَرْاءَةُ الصَّالِحَةُ\n_\"Khairu mata'i ad-dunya al-mar'atush-shalihah\"_";

    private final AcaraProperties props;
    private final TandaTiket tanda;
    private final MailService mail;
    private final WhatsAppService wa;
    private final String webUrl;

    public NotifikasiAcara(AcaraProperties props, TandaTiket tanda, MailService mail, WhatsAppService wa,
                           @Value("${annisa.web-url:https://annisaonline.id}") String webUrl) {
        this.props = props;
        this.tanda = tanda;
        this.mail = mail;
        this.wa = wa;
        this.webUrl = webUrl.replaceAll("/+$", "");
    }

    public String urlTiket(JenisAcara j, String noReg) {
        return urlTiket(j.slug, noReg);
    }

    public String urlCheckin(JenisAcara j, String noReg) {
        return urlCheckin(j.slug, noReg);
    }

    public String urlTiket(String slug, String noReg) {
        return webUrl + "/" + slug + "/tiket/" + noReg + "?t=" + tanda.buat(slug, noReg);
    }

    public String urlCheckin(String slug, String noReg) {
        return webUrl + "/" + slug + "/checkin/" + noReg + "?t=" + tanda.buat(slug, noReg);
    }

    public String urlBayar(JenisAcara j, String token) {
        return webUrl + "/" + j.slug + "/bayar/" + token;
    }

    /** E-tiket: email berlampiran PDF & WhatsApp bertautan unduh. */
    public void eTiket(JenisAcara j, Peserta p) {
        AcaraProperties.Info info = props.info(j);
        String link = urlTiket(j, p.registrationId());
        if (ada(p.email())) {
            try {
                byte[] pdf = ETiketPdf.buat(info, p, urlCheckin(j, p.registrationId()));
                String isi = "<p>Yth. <b>" + h(p.nama()) + "</b>,</p><p>Terima kasih, data Anda telah kami terima dengan Nomor Registrasi <b>"
                        + p.registrationId() + "</b>.</p>" + ringkasPeserta(p) + acaraHtml(info)
                        + "<p>E-tiket terlampir. Mohon tunjukkan e-tiket (cetak/digital) saat check-in. Tiket juga dapat dibuka di <a href=\"" + link + "\">"
                        + h(link) + "</a>.</p><p>Jazakumullahu khairan katsiran.<br><b>Admin PP Pemudi PERSIS</b></p>";
                mail.sendHtmlEmailWithAttachment(p.email().trim(), "E-Tiket " + info.getNama() + " — Nomor Registrasi " + p.registrationId(),
                        AjuanService.bingkai(isi), "e-tiket-" + j.slug + "-" + p.registrationId() + ".pdf", pdf, "application/pdf");
            } catch (Exception e) {
                log.error("Email e-tiket {} {} gagal: {}", j.slug, p.registrationId(), e.getMessage());
            }
        }
        if (ada(p.noHp())) {
            StringBuilder m = new StringBuilder(pembuka()).append(info.getEmoji()).append(" *E-Tiket ").append(info.getNama()).append("* ")
                    .append(info.getEmoji()).append("\n\nYth. *").append(p.nama()).append("*,\n\nTerima kasih, data Anda telah kami terima dengan Nomor Registrasi *")
                    .append(p.registrationId()).append("*.\n\n📌 *Status:* ").append(Peserta.labelStatusAnggota(p.statusAnggota())).append('\n');
            if (p.anggota()) {
                m.append("🆔 *NPA:* ").append(p.npa()).append('\n');
                if (ada(p.namaPc())) {
                    m.append("📍 *PC:* ").append(p.namaPc()).append('\n');
                }
            }
            if (p.infaq() != null && p.infaq() > 0) {
                m.append("💝 *Infaq:* ").append(rupiah(p.infaq())).append(" (terima kasih)\n");
            }
            m.append(acaraWa(info)).append("\nMohon tunjukkan e-tiket saat check-in.\nLink e-tiket: ").append(link).append("\n\n").append(PENUTUP);
            kirimWa(p, m.toString());
        }
    }

    public void cadangan(JenisAcara j, Peserta p, int nomorAntrean) {
        AcaraProperties.Info info = props.info(j);
        String isi = "Terima kasih, kuota peserta sudah terpenuhi sehingga Anda kami catat sebagai *cadangan* dengan Nomor Registrasi *"
                + p.registrationId() + "*.\n\n🔢 *Nomor antrean:* " + nomorAntrean
                + "\n\nBelum perlu membayar infaq. Bila ada kursi yang kosong, kami akan menghubungi Anda sesuai urutan antrean beserta link pembayaran.\n";
        kirim(j, p, "Daftar Cadangan " + info.getNama() + " — Nomor Registrasi " + p.registrationId(), "Daftar Cadangan " + info.getNama(), isi);
    }

    public void dinaikkan(JenisAcara j, Peserta p, String linkBayar, String batasBayar) {
        AcaraProperties.Info info = props.info(j);
        String isi = "Alhamdulillah, Anda yang sebelumnya berada di daftar cadangan (Nomor Registrasi *" + p.registrationId()
                + "*) kini mendapat kursi peserta.\n\nMohon selesaikan infaq dan unggah bukti transfer melalui link berikut. E-tiket akan dikirim setelah bukti transfer diterima:\n"
                + linkBayar + "\n\n⏰ *Batas waktu:* " + batasBayar + "\nBila lewat dari batas waktu, kursi akan dialihkan ke peserta cadangan berikutnya.\n";
        kirim(j, p, "Kursi " + info.getNama() + " Tersedia — Selesaikan Infaq (" + p.registrationId() + ")", "Kursi " + info.getNama() + " Tersedia", isi);
    }

    public void kedaluwarsa(JenisAcara j, Peserta p, String batasBayar) {
        AcaraProperties.Info info = props.info(j);
        String isi = "Mohon maaf, batas waktu pembayaran kursi " + info.getNama() + " untuk Nomor Registrasi *" + p.registrationId()
                + "* telah berakhir pada " + batasBayar + ", sehingga kursi dialihkan ke peserta cadangan berikutnya.\n\nBila ada kendala, silakan hubungi panitia.\n";
        kirim(j, p, "Batas Waktu Pembayaran " + info.getNama() + " Terlewat (" + p.registrationId() + ")", "Batas Waktu Pembayaran Terlewat", isi);
    }

    /** E-syahadah lewat email berlampiran PDF; true bila terkirim. */
    public boolean esyahadah(JenisAcara j, Peserta p, String nama, byte[] pdf) {
        if (!ada(p.email())) {
            return false;
        }
        AcaraProperties.Info info = props.info(j);
        try {
            String isi = "<p>Bismillahirrahmanirrahim,<br>Assalamu'alaikum warahmatullahi wabarakatuh,</p><p>Yth. <b>" + h(nama) + "</b>.</p>"
                    + "<p>Jazakillahu khairan atas kehadiran Anda pada " + h(info.getNama()) + " Grand Launching Muktamar XIII Pemudi PERSIS.</p>"
                    + acaraHtml(info) + "<p>Sebagai tanda partisipasi, bersama email ini kami lampirkan e-syahadah (sertifikat) Anda dalam format PDF. "
                    + "Silakan diunduh dan disimpan.</p><p>Semoga ilmu yang didapat bermanfaat dan menjadi bekal untuk menjadi perempuan yang berdaya dan bermakna.</p>"
                    + "<p>Wassalamu'alaikum warahmatullahi wabarakatuh.<br><b>Admin PP Pemudi PERSIS</b></p>";
            mail.sendHtmlEmailWithAttachment(p.email().trim(), "E-Syahadah " + info.getNama() + " — " + nama, AjuanService.bingkai(isi),
                    "e-syahadah-" + j.slug + "-" + p.registrationId() + ".pdf", pdf, "application/pdf");
            return true;
        } catch (Exception e) {
            log.error("Email e-syahadah {} {} gagal: {}", j.slug, p.registrationId(), e.getMessage());
            return false;
        }
    }

    // ------------------------------------------------------------------ funwalk

    /** Tautan wa.me pemesanan jersey; null bila nomor belum diatur. */
    public static String tautanJersey(String nomor) {
        String n = nomor == null ? "" : nomor.replaceAll("[^0-9]", "");
        return n.isEmpty() ? null : "https://wa.me/" + n + "?text=" + URLEncoder.encode("Bismillah, mau order Jersey Pemudi Persis", StandardCharsets.UTF_8)
                .replace("+", "%20");
    }

    /** E-tiket funwalk: PDF peserta dengan nomor doorprize, ketua regu & anjuran jersey. */
    public static byte[] eTiketFunwalkPdf(AcaraProperties.Info info, Peserta p, String urlCheckin, String ketuaRegu, String kontakKetua,
                                          String jerseyKontak) {
        List<String[]> tambahan = ada(ketuaRegu) ? List.<String[]>of(new String[]{"Ketua Regu", ketuaRegu + (ada(kontakKetua) ? " (" + kontakKetua + ")" : "")})
                : List.of();
        String n = jerseyKontak == null ? "" : jerseyKontak.replaceAll("[^0-9]", "");
        return ETiketPdf.buat(info, p, urlCheckin, "Nomor Registrasi / Doorprize", tambahan,
                List.of("Dianjurkan memakai Jersey Pemudi. Pemesanan: " + (n.isEmpty() ? "akan diinformasikan kemudian" : "+" + n)));
    }

    public void eTiketFunwalk(Peserta p, String ketuaRegu, String kontakKetua, boolean ikhwan, String jerseyKontak) {
        AcaraProperties.Info info = props.info(FUNWALK);
        String sapaan = ikhwan ? "ikhwan" : "ukhti";
        String link = urlTiket(FUNWALK, p.registrationId());
        String jersey = tautanJersey(jerseyKontak);
        if (ada(p.email())) {
            try {
                byte[] pdf = eTiketFunwalkPdf(info, p, urlCheckin(FUNWALK, p.registrationId()), ketuaRegu, kontakKetua, jerseyKontak);
                StringBuilder isi = new StringBuilder("<p>").append(kapital(sapaan)).append(" <b>").append(h(p.nama())).append("</b>,</p><p>Data ")
                        .append(sapaan).append(" telah kami terima dengan Nomor Registrasi <b>").append(p.registrationId())
                        .append("</b>. Nomor registrasi ini juga berlaku sebagai <b>Nomor Doorprize</b> ").append(sapaan).append(".</p>")
                        .append(ringkasPeserta(p));
                if (ada(ketuaRegu)) {
                    isi.insert(isi.length() - 4, "<br>Ketua Regu: <b>" + h(ketuaRegu) + "</b> (" + h(kontakKetua) + ")");
                }
                isi.append(funwalkHtml(info)).append("<p>Dianjurkan memakai Jersey Pemudi. Pemesanan jersey: ")
                        .append(jersey == null ? "akan diinformasikan kemudian" : "<a href=\"" + jersey + "\">" + h(jersey) + "</a>")
                        .append("</p><p>E-tiket terlampir. Mohon tunjukkan e-tiket ini saat check-in. Tiket juga dapat dibuka di <a href=\"").append(link)
                        .append("\">").append(h(link)).append("</a>.</p><p>").append(ikhwan ? "Barakallahu fiika" : "Barakallahu fiiki")
                        .append(" — Jazakumullahu khairan katsiran.<br><b>Admin PP Pemudi PERSIS</b></p>");
                mail.sendHtmlEmailWithAttachment(p.email().trim(), "E-Tiket " + info.getNama() + " — Nomor Registrasi " + p.registrationId(),
                        AjuanService.bingkai(isi.toString()), "e-tiket-funwalk-" + p.registrationId() + ".pdf", pdf, "application/pdf");
            } catch (Exception e) {
                log.error("Email e-tiket funwalk {} gagal: {}", p.registrationId(), e.getMessage());
            }
        }
        if (ada(p.noHp())) {
            StringBuilder m = new StringBuilder(pembuka()).append(info.getEmoji()).append(" *E-Tiket ").append(info.getNama()).append("* ")
                    .append(info.getEmoji()).append("\n\n").append(kapital(sapaan)).append(" *").append(p.nama()).append("*,\n\nData ").append(sapaan)
                    .append(" telah kami terima dengan Nomor Registrasi *").append(p.registrationId()).append("*.\nNomor registrasi ini juga berlaku sebagai *Nomor Doorprize* ")
                    .append(sapaan).append(".\n\n📌 *Status:* ").append(Peserta.labelStatusAnggota(p.statusAnggota())).append('\n');
            if (p.anggota()) {
                m.append("🆔 *NPA:* ").append(p.npa()).append('\n');
                if (ada(p.namaPc())) {
                    m.append("📍 *PC:* ").append(p.namaPc()).append('\n');
                }
                if (ada(ketuaRegu)) {
                    m.append("🧕 *Ketua Regu:* ").append(ketuaRegu).append(" (").append(kontakKetua).append(")\n");
                }
            }
            m.append("\n🎉 *").append(info.getTema()).append("*\n").append(info.getWaktu()).append('\n');
            if (ada(info.getTempat())) {
                m.append("📍 ").append(info.getTempat()).append('\n');
            }
            if (ada(info.getPengisi())) {
                m.append("\n🕌 ").append(info.getPengisi()).append('\n');
            }
            m.append("\n👕 Dianjurkan memakai Jersey Pemudi. Pemesanan jersey: ").append(jersey == null ? "akan diinformasikan kemudian" : jersey)
                    .append("\n\nMohon tunjukkan e-tiket ini saat check-in.\nLink e-tiket: ").append(link).append("\n\n_")
                    .append(ikhwan ? "Barakallahu fiika" : "Barakallahu fiiki").append(" — ").append(PENUTUP.substring(1));
            kirimWa(p, m.toString());
        }
    }

    /** Pemberitahuan pendaftar baru ke nomor WhatsApp admin funwalk. */
    public void adminFunwalk(Peserta p, String nomorAdmin) {
        if (!ada(nomorAdmin)) {
            return;
        }
        StringBuilder m = new StringBuilder("🔔 *Registrasi Baru — ").append(props.info(FUNWALK).getNama()).append("* 🔔\n\n*No. Registrasi:* ")
                .append(p.registrationId()).append("\n*Status:* ").append(Peserta.labelStatusAnggota(p.statusAnggota())).append("\n*Nama:* ").append(p.nama()).append('\n');
        if (p.anggota()) {
            m.append("*NPA:* ").append(p.npa()).append('\n');
        }
        if (ada(p.namaPc())) {
            m.append("*PC:* ").append(p.namaPc()).append('\n');
        }
        m.append("*No HP:* ").append(ada(p.noHp()) ? p.noHp() : "-").append("\n*Email:* ").append(ada(p.email()) ? p.email() : "-");
        try {
            wa.sendWelcomeNotification(nomorAdmin, m.toString());
        } catch (Exception e) {
            log.error("WhatsApp admin funwalk {} gagal: {}", p.registrationId(), e.getMessage());
        }
    }

    private static String funwalkHtml(AcaraProperties.Info i) {
        return "<p style=\"padding:12px 16px;background:#fdf2f8;border-radius:8px\"><b>" + h(i.getTema()) + "</b><br>" + h(i.getWaktu())
                + (ada(i.getTempat()) ? "<br>Lokasi: " + h(i.getTempat()) : "") + (ada(i.getPengisi()) ? "<br><br><b>" + h(i.getPengisi()) + "</b>" : "") + "</p>";
    }

    private static String kapital(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Teks WhatsApp (format *tebal*) juga dipakai untuk email dengan konversi sederhana ke HTML. */
    private void kirim(JenisAcara j, Peserta p, String subjek, String judulWa, String isi) {
        AcaraProperties.Info info = props.info(j);
        if (ada(p.email())) {
            try {
                String html = "<p>Yth. <b>" + h(p.nama()) + "</b>,</p>" + keHtml(isi) + acaraHtml(info)
                        + "<p>Jazakumullahu khairan katsiran.<br><b>Admin PP Pemudi PERSIS</b></p>";
                mail.sendHtmlEmail(p.email().trim(), subjek, AjuanService.bingkai(html));
            } catch (Exception e) {
                log.error("Email acara {} {} gagal: {}", j.slug, p.registrationId(), e.getMessage());
            }
        }
        if (ada(p.noHp())) {
            kirimWa(p, pembuka() + info.getEmoji() + " *" + judulWa + "* " + info.getEmoji() + "\n\nYth. *" + p.nama() + "*,\n\n" + isi
                    + acaraWa(info) + "\n" + PENUTUP);
        }
    }

    private void kirimWa(Peserta p, String pesan) {
        try {
            wa.sendWelcomeNotification(p.noHp(), pesan);
        } catch (Exception e) {
            log.error("WhatsApp acara {} gagal: {}", p.registrationId(), e.getMessage());
        }
    }

    public static String keHtml(String wa) {
        StringBuilder sb = new StringBuilder();
        for (String par : wa.strip().split("\n\n")) {
            sb.append("<p>").append(h(par).replaceAll("\\*([^*]+)\\*", "<b>$1</b>").replace("\n", "<br>")).append("</p>");
        }
        return sb.toString().replaceAll("(https?://[^\\s<]+)", "<a href=\"$1\">$1</a>");
    }

    private static String ringkasPeserta(Peserta p) {
        StringBuilder sb = new StringBuilder("<p>Status: <b>").append(Peserta.labelStatusAnggota(p.statusAnggota())).append("</b>");
        if (p.anggota()) {
            sb.append("<br>NPA: <b>").append(h(p.npa())).append("</b>");
            if (ada(p.namaPc())) {
                sb.append("<br>PC: <b>").append(h(p.namaPc())).append("</b>");
            }
        }
        if (p.infaq() != null && p.infaq() > 0) {
            sb.append("<br>Infaq: <b>").append(rupiah(p.infaq())).append("</b> (terima kasih)");
        }
        return sb.append("</p>").toString();
    }

    private static String acaraHtml(AcaraProperties.Info i) {
        return "<p style=\"padding:12px 16px;background:#fdf2f8;border-radius:8px\"><b>" + h(i.getJudul()) + "</b><br>&ldquo;" + h(i.getTema())
                + "&rdquo;<br>" + h(i.getPengisi()) + "<br>" + h(i.getWaktu()) + "<br>Lokasi: " + h(i.getTempat()) + "</p>";
    }

    private static String acaraWa(AcaraProperties.Info i) {
        return "\n" + i.getEmoji() + " *" + i.getJudul() + "*\n\"" + i.getTema() + "\"\n" + i.getPengisi() + "\n" + i.getWaktu() + "\n📍 " + i.getTempat() + "\n";
    }

    private static String pembuka() {
        return "_Bismillahirrahmanirrahim_\n_Assalamu'alaikum warahmatullahi wabarakatuh_\n\n";
    }

    static String rupiah(int n) {
        return "Rp " + NumberFormat.getIntegerInstance(Locale.forLanguageTag("id")).format(n);
    }

    private static boolean ada(String s) {
        return s != null && !s.isBlank();
    }

    private static String h(String s) {
        return s == null ? "" : HtmlUtils.htmlEscape(s);
    }
}

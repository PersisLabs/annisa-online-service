package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import lombok.RequiredArgsConstructor;
import id.or.persis.pemudi.annisaservice.dto.infaq.PembayaranInfaqDto;
import id.or.persis.pemudi.annisaservice.dto.infaq.RekeningInfaqDto;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.HtmlUtils;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 26/12/26
 * Time: 15.05
 */
/**
 * Notifikasi infaq lewat WhatsApp & email: kwitansi setelah verifikasi, konfirmasi baru ke bendahara, pengingat tunggakan.
 * Semuanya mengikuti sakelar annisa.infaq.notifikasi.aktif kecuali contoh pengingat yang diminta pengguna untuk dirinya.
 */
@Log4j2
@Component
@RequiredArgsConstructor
public class NotifikasiInfaq {

    /** Data penerima; telp/email boleh kosong (kanal itu dilewati). */
    public record Penerima(String nama, String telp, String email) {
    }

    private final WhatsAppService whatsAppService;
    private final MailService mailService;

    @Value("${annisa.infaq.notifikasi.aktif:false}")
    boolean aktif;

    @Value("${annisa.web-url:https://annisaonline.id}")
    String webUrl = "https://annisaonline.id";

    /** Data pengingat tunggakan seorang anggota. */
    public record Pengingat(String nama, int bulanTunggak, long nominalTunggak, List<String> periode, RekeningInfaqDto rekening,
                            boolean contoh) {
    }

    public boolean aktif() {
        return aktif;
    }

    /** Kirim setelah transaksi di-commit, agar tidak ada pesan untuk verifikasi yang batal tersimpan. */
    public void setelahVerifikasi(Penerima p, KwitansiInfaqPdf.Data d) {
        if (!aktif) {
            log.info("Notifikasi infaq nonaktif; kwitansi {} tidak dikirim", d.noTransaksi());
            return;
        }
        Runnable kirim = () -> kirim(p, d);
        setelahCommit(kirim);
    }

    /** Kabari bendahara dalam cakupan bahwa ada konfirmasi transfer baru dari anggota (setelah commit). */
    public void konfirmasiBaru(List<Penerima> bendahara, PembayaranInfaqDto p) {
        if (!aktif || bendahara.isEmpty()) {
            return;
        }
        setelahCommit(() -> {
            String wa = pesanBendahara(p, webUrl);
            String judul = "Konfirmasi transfer infaq baru " + p.noTransaksi();
            String html = "<p>Assalamu'alaikum,</p><p>Ada konfirmasi transfer infaq yang menunggu verifikasi:</p><p><b>"
                    + HtmlUtils.htmlEscape(p.nama()) + "</b> (" + HtmlUtils.htmlEscape(p.npa()) + ") · "
                    + KwitansiInfaqPdf.rupiah(p.jumlah()) + " · " + HtmlUtils.htmlEscape(KwitansiInfaqPdf.rentang(p.periode()))
                    + "<br>No. " + HtmlUtils.htmlEscape(p.noTransaksi()) + "</p><p>Periksa di <a href=\"" + webUrl
                    + "/keuangan/verifikasi\">Verifikasi Infaq</a>.</p>";
            for (Penerima b : bendahara) {
                kirimTeks(b, wa, judul, html, p.noTransaksi());
            }
        });
    }

    /** Kirim satu pengingat tunggakan; mengembalikan kanal yang berhasil, mis. "WA,EMAIL" (kosong bila tidak ada). */
    public String pengingat(Penerima p, Pengingat d) {
        String wa = pesanPengingat(d, webUrl);
        String judul = (d.contoh() ? "[Contoh] " : "") + "Pengingat infaq anggota Pemudi PERSIS";
        String html = surelPengingat(d, webUrl);
        return kirimTeks(p, wa, judul, html, "pengingat " + d.nama());
    }

    private String kirimTeks(Penerima p, String wa, String judul, String html, String rujukan) {
        StringBuilder kanal = new StringBuilder();
        if (p.telp() != null && !p.telp().isBlank()) {
            try {
                whatsAppService.sendWelcomeNotification(p.telp(), wa);
                kanal.append("WA");
            } catch (Exception e) {
                log.error("WhatsApp infaq ({}) gagal: {}", rujukan, e.getMessage());
            }
        }
        if (p.email() != null && !p.email().isBlank()) {
            try {
                mailService.sendHtmlEmail(p.email(), judul, html);
                kanal.append(kanal.isEmpty() ? "" : ",").append("EMAIL");
            } catch (Exception e) {
                log.error("Email infaq ({}) gagal: {}", rujukan, e.getMessage());
            }
        }
        return kanal.toString();
    }

    private static void setelahCommit(Runnable kirim) {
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

    void kirim(Penerima p, KwitansiInfaqPdf.Data d) {
        String rentang = KwitansiInfaqPdf.rentang(d.periode());
        String jumlah = KwitansiInfaqPdf.rupiah(d.jumlah());
        if (p.telp() != null && !p.telp().isBlank()) {
            try {
                whatsAppService.sendWelcomeNotification(p.telp(), pesanWa(p.nama(), jumlah, rentang, d.noTransaksi(),
                        p.email() != null && !p.email().isBlank()));
            } catch (Exception e) {
                log.error("WhatsApp infaq {} gagal: {}", d.noTransaksi(), e.getMessage());
            }
        }
        if (p.email() != null && !p.email().isBlank()) {
            try {
                mailService.sendHtmlEmailWithAttachment(p.email(), "Kwitansi Infaq Anggota " + d.noTransaksi(),
                        surel(p.nama(), jumlah, rentang, d.noTransaksi()), "Kwitansi-" + d.noTransaksi() + ".pdf",
                        KwitansiInfaqPdf.buat(d), "application/pdf");
            } catch (Exception e) {
                log.error("Email infaq {} gagal: {}", d.noTransaksi(), e.getMessage());
            }
        }
    }

    static String pesanBendahara(PembayaranInfaqDto p, String web) {
        return "Assalamu'alaikum,\n\nAda konfirmasi transfer infaq yang menunggu verifikasi:\n"
                + p.nama() + " (" + p.npa() + ") · *" + KwitansiInfaqPdf.rupiah(p.jumlah()) + "* · " + KwitansiInfaqPdf.rentang(p.periode())
                + "\nNo. " + p.noTransaksi() + "\n\nPeriksa di " + web + "/keuangan/verifikasi";
    }

    static String pesanPengingat(Pengingat d, String web) {
        RekeningInfaqDto r = d.rekening();
        return (d.contoh() ? "[CONTOH PENGINGAT]\n\n" : "")
                + "Assalamu'alaikum ukhti " + d.nama() + ",\n\n"
                + "Ini pengingat infaq anggota Pemudi PERSIS. Tercatat tunggakan *" + KwitansiInfaqPdf.rupiah(d.nominalTunggak())
                + "* untuk *" + d.bulanTunggak() + " bulan* (" + KwitansiInfaqPdf.rentang(d.periode()) + ").\n\n"
                + "Silakan transfer ke " + r.bank() + " " + r.nomor() + " a.n. " + r.atasNama()
                + ", lalu kirim konfirmasi beserta bukti transfer di " + web + "/infaq-saya\n\n"
                + "Abaikan pesan ini bila sudah membayar.\n\nJazakillahu khairan katsiran.\nPimpinan Pusat Pemudi PERSIS";
    }

    static String surelPengingat(Pengingat d, String web) {
        RekeningInfaqDto r = d.rekening();
        return (d.contoh() ? "<p><i>Ini contoh pengingat yang Anda minta dari Laporan Infaq.</i></p>" : "")
                + "<p>Assalamu'alaikum ukhti " + HtmlUtils.htmlEscape(d.nama()) + ",</p>"
                + "<p>Ini pengingat infaq anggota Pemudi PERSIS. Tercatat tunggakan <b>" + KwitansiInfaqPdf.rupiah(d.nominalTunggak())
                + "</b> untuk <b>" + d.bulanTunggak() + " bulan</b> (" + HtmlUtils.htmlEscape(KwitansiInfaqPdf.rentang(d.periode())) + ").</p>"
                + "<p>Silakan transfer ke <b>" + HtmlUtils.htmlEscape(r.bank()) + " " + HtmlUtils.htmlEscape(r.nomor()) + "</b> a.n. "
                + HtmlUtils.htmlEscape(r.atasNama()) + ", lalu kirim konfirmasi beserta bukti transfer di <a href=\"" + web
                + "/infaq-saya\">Infaq Saya</a>.</p><p>Abaikan pesan ini bila sudah membayar.</p>"
                + "<p>Jazakillahu khairan katsiran.<br>Pimpinan Pusat Pemudi PERSIS</p>";
    }

    static String pesanWa(String nama, String jumlah, String rentang, String no, boolean adaEmail) {
        return "Assalamu'alaikum ukhti " + nama + ",\n\n"
                + "Infaq anggota sebesar *" + jumlah + "* untuk *" + rentang + "* telah diterima dan diverifikasi.\n"
                + "No. transaksi: " + no + "\n\n"
                + (adaEmail ? "Kwitansi elektronik dikirim ke email ukhti dan bisa diunduh di Annisa Online.\n\n"
                : "Kwitansi elektronik bisa diunduh di Annisa Online.\n\n")
                + "Jazakillahu khairan katsiran.\nPimpinan Pusat Pemudi PERSIS";
    }

    static String surel(String nama, String jumlah, String rentang, String no) {
        return "<p>Assalamu'alaikum ukhti " + HtmlUtils.htmlEscape(nama) + ",</p>"
                + "<p>Infaq anggota sebesar <b>" + jumlah + "</b> untuk <b>" + HtmlUtils.htmlEscape(rentang)
                + "</b> telah diterima dan diverifikasi.</p>"
                + "<p>No. transaksi: " + HtmlUtils.htmlEscape(no) + ". Kwitansi elektronik terlampir.</p>"
                + "<p>Jazakillahu khairan katsiran.<br>Pimpinan Pusat Pemudi PERSIS</p>";
    }
}

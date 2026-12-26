package id.or.persis.pemudi.annisaservice.service.infaq;

import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.HtmlUtils;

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
/** WhatsApp & email (berlampiran kwitansi) ke anggota setelah pembayaran infaqnya terverifikasi. */
@Log4j2
@Component
@RequiredArgsConstructor
public class NotifikasiInfaq {

    /** Data penerima; telp/email boleh kosong (kanal itu dilewati). */
    public record Penerima(String nama, String telp, String email) {
    }

    private final WhatsAppService whatsAppService;
    private final MailService mailService;

    /** Kirim setelah transaksi di-commit, agar tidak ada pesan untuk verifikasi yang batal tersimpan. */
    public void setelahVerifikasi(Penerima p, KwitansiInfaqPdf.Data d) {
        Runnable kirim = () -> kirim(p, d);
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

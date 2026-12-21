package id.or.persis.pemudi.annisaservice.service.anggota;

import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Cabang;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Daerah;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Wilayah;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 06.17
 */
class CakupanAnggotaTest {

    private static Anggota anggota(String npa, String pw, String pd, String pc, String pj) {
        Anggota a = new Anggota();
        a.setNpa(npa);
        a.setPw(Wilayah.builder().kdPw(pw).build());
        a.setPd(Daerah.builder().kdPd(pd).build());
        a.setPc(Cabang.builder().kdPc(pc).build());
        a.setPj(pj);
        return a;
    }

    private final Anggota bandung = anggota("24.0001", "PW001", "PD001", "PC002", "PJ01");

    @Test
    void ppMencakupSemua() {
        assertThat(CakupanAnggota.mencakup(CakupanWilayah.builder().tingkat("PP").build(), bandung)).isTrue();
    }

    @Test
    void pwPdPcMencocokkanKodeMasingMasing() {
        assertThat(CakupanAnggota.mencakup(CakupanWilayah.builder().tingkat("PW").pw("PW001").build(), bandung)).isTrue();
        assertThat(CakupanAnggota.mencakup(CakupanWilayah.builder().tingkat("PW").pw("PW002").build(), bandung)).isFalse();
        assertThat(CakupanAnggota.mencakup(CakupanWilayah.builder().tingkat("PD").pd("PD001").build(), bandung)).isTrue();
        assertThat(CakupanAnggota.mencakup(CakupanWilayah.builder().tingkat("PC").pc("PC009").build(), bandung)).isFalse();
    }

    @Test
    void pjButuhPcDanPjSama() {
        assertThat(CakupanAnggota.mencakup(CakupanWilayah.builder().tingkat("PJ").pc("PC002").pj("PJ01").build(), bandung)).isTrue();
        assertThat(CakupanAnggota.mencakup(CakupanWilayah.builder().tingkat("PJ").pc("PC002").pj("PJ02").build(), bandung)).isFalse();
    }

    @Test
    void anggotaBiasaHanyaDiriSendiri() {
        assertThat(CakupanAnggota.mencakup(CakupanWilayah.builder().tingkat("ANGGOTA").npa("24.0001").build(), bandung)).isTrue();
        assertThat(CakupanAnggota.mencakup(CakupanWilayah.builder().tingkat("ANGGOTA").npa("24.0002").build(), bandung)).isFalse();
    }

    @Test
    void kodeCakupanKosongTidakMencakupApaPun() {
        assertThat(CakupanAnggota.mencakup(CakupanWilayah.builder().tingkat("PW").build(), bandung)).isFalse();
        assertThat(CakupanAnggota.mencakup(CakupanWilayah.builder().tingkat("PC").pc("").build(), bandung)).isFalse();
        assertThat(CakupanAnggota.mencakup(null, bandung)).isFalse();
    }
}

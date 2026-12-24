package id.or.persis.pemudi.annisaservice.service.auth;

import id.or.persis.pemudi.annisaservice.dto.auth.AkunPublikDto;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.publik.PenjagaPublik;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
@ExtendWith(MockitoExtension.class)
class AkunPublikServiceTest {

    @Mock
    JdbcTemplate jdbc;
    @Mock
    PasswordEncoder encoder;
    @Mock
    PenjagaPublik penjaga;
    @Mock
    MailService mail;

    AkunPublikService service;

    @BeforeEach
    void setUp() {
        // Executor langsung: email terkirim seketika agar bisa diperiksa.
        service = new AkunPublikService(jdbc, encoder, penjaga, mail, Runnable::run, "https://contoh.test/");
    }

    static Map<String, Object> baris(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    @Test
    void tokenAcakDisimpanSebagaiHashDenganKedaluwarsa() {
        String t = AkunPublikService.token();
        assertThat(t).matches("^[A-Za-z0-9_-]{43}$").isNotEqualTo(AkunPublikService.token());
        String s = AkunPublikService.simpanan(t, Duration.ofMinutes(60));
        assertThat(s).startsWith(AkunPublikService.sha256(t) + ":").doesNotContain(t);
        assertThat(AkunPublikService.kedaluwarsa(s)).isFalse();
        assertThat(AkunPublikService.kedaluwarsa("abc:" + Instant.now().minusSeconds(1).getEpochSecond())).isTrue();
        assertThat(AkunPublikService.kedaluwarsa("token-lama-tanpa-waktu")).isTrue();
    }

    @Test
    void aturanKataSandiDanSamaranEmail() {
        assertThatThrownBy(() -> AkunPublikService.sandi("pendek1")).hasMessageContaining("minimal 8");
        assertThatThrownBy(() -> AkunPublikService.sandi("hanyahuruf")).hasMessageContaining("huruf dan angka");
        assertThatThrownBy(() -> AkunPublikService.sandi("12345678")).hasMessageContaining("huruf dan angka");
        AkunPublikService.sandi("rahasia123");
        assertThat(AkunPublikService.samarkan("siti.contoh@mail.test")).isEqualTo("s***@mail.test");
        assertThat(AkunPublikService.samarkan("")).isNull();
    }

    @Test
    void cekNpaMenolakFormatSalahDanAkunAktif() {
        assertThatThrownBy(() -> service.cekNpa("123", "1.1.1.1")).hasMessageContaining("Format NPA");
        when(jdbc.queryForList(contains("from t_anggota"), eq("21.0001"))).thenReturn(List.of(baris("npa", "21.0001", "nama_lengkap", "SITI", "email", "siti@mail.test")));
        when(jdbc.queryForList(contains("from t_login"), eq("21.0001"))).thenReturn(List.of(baris("email_confirm", 1)));
        assertThatThrownBy(() -> service.cekNpa("21.0001", "1.1.1.1")).hasMessageContaining("sudah punya akun");
        when(jdbc.queryForList(contains("from t_anggota"), eq("99.9999"))).thenReturn(List.of());
        assertThatThrownBy(() -> service.cekNpa("99.9999", "1.1.1.1")).hasMessageContaining("belum terdaftar");
    }

    @Test
    void daftarBaruMengirimTautanKeEmailDataAnggota() {
        when(jdbc.queryForList(contains("from t_anggota"), eq("21.0001"))).thenReturn(List.of(baris("npa", "21.0001", "nama_lengkap", "SITI <b>", "email", "siti@mail.test")));
        when(jdbc.queryForList(contains("from t_login where npa = ? for update"), eq("21.0001"))).thenReturn(List.of());
        when(encoder.encode("rahasia123")).thenReturn("$2a$hash");
        var p = service.daftar(new AkunPublikDto.Daftar("21.0001", "rahasia123", "cap", ""), "1.1.1.1");
        assertThat(p.pesan()).contains("s***@mail.test").contains("21.0001");
        verify(penjaga).periksaKirim("1.1.1.1", "cap", "");
        verify(penjaga).periksaKunci("daftar:21.0001", 5);
        verify(jdbc).update(startsWith("insert into t_login"), anyString(), eq("21.0001"), eq("21.0001"), eq("siti@mail.test"), eq("$2a$hash"), anyString());
        verify(jdbc).update(startsWith("insert into t_role_user"), eq(1), anyString());
        ArgumentCaptor<String> html = ArgumentCaptor.forClass(String.class);
        verify(mail).sendHtmlEmail(eq("siti@mail.test"), eq("Aktivasi Akun Annisa Online"), html.capture());
        assertThat(html.getValue()).contains("https://contoh.test/activation/").contains("SITI &lt;b&gt;").doesNotContain("rahasia123");
    }

    @Test
    void daftarTanpaEmailAnggotaDitolak() {
        when(jdbc.queryForList(contains("from t_anggota"), eq("21.0001"))).thenReturn(List.of(baris("npa", "21.0001", "nama_lengkap", "SITI", "email", null)));
        assertThatThrownBy(() -> service.daftar(new AkunPublikDto.Daftar("21.0001", "rahasia123", null, null), "1.1.1.1"))
                .hasMessageContaining("Email ukhti belum tercatat");
        verify(jdbc, never()).update(startsWith("insert into t_login"), any(Object[].class));
    }

    @Test
    void lupaSelaluMenjawabSama() {
        when(jdbc.queryForList(contains("from t_login l join t_anggota"), eq("tidak@ada.test"), eq("tidak@ada.test"))).thenReturn(List.of());
        var p = service.lupa(new AkunPublikDto.Lupa(" Tidak@Ada.test ", null, null), "1.1.1.1");
        assertThat(p.pesan()).isEqualTo(AkunPublikService.PESAN_LUPA);
        verify(penjaga).periksaKunci("lupa:tidak@ada.test", 3);
        verify(mail, never()).sendHtmlEmail(anyString(), anyString(), anyString());

        when(jdbc.queryForList(contains("from t_login l join t_anggota"), eq("21.0001"), eq("21.0001")))
                .thenReturn(List.of(baris("id_login", "abc", "npa", "21.0001", "nama_lengkap", "SITI", "email", "siti@mail.test")));
        assertThat(service.lupa(new AkunPublikDto.Lupa("21.0001", null, null), "1.1.1.1").pesan()).isEqualTo(AkunPublikService.PESAN_LUPA);
        verify(jdbc).update(startsWith("update t_login set reset_password_token"), anyString(), eq("abc"));
        verify(mail).sendHtmlEmail(eq("siti@mail.test"), eq("Reset Akun Annisa Online"), contains("https://contoh.test/password/reset/"));
    }

    @Test
    void tokenSalahAtauKedaluwarsaDitolak() {
        assertThatThrownBy(() -> service.cekReset("pendek", "1.1.1.1")).hasMessageContaining("tidak valid");
        String t = AkunPublikService.token();
        when(jdbc.queryForList(contains("reset_password_token like ?"), eq(AkunPublikService.sha256(t) + ":%")))
                .thenReturn(List.of(baris("id_login", "abc", "npa", "21.0001", "nama_lengkap", "SITI",
                        "reset_password_token", AkunPublikService.sha256(t) + ":" + Instant.now().minusSeconds(5).getEpochSecond())));
        assertThatThrownBy(() -> service.reset(new AkunPublikDto.Reset(t, "rahasia123"), "1.1.1.1")).hasMessageContaining("kedaluwarsa");
        verify(jdbc, never()).update(startsWith("update t_login set password"), any(Object[].class));
    }

    @Test
    void resetBerhasilMenghapusToken() {
        String t = AkunPublikService.token();
        when(jdbc.queryForList(contains("reset_password_token like ?"), eq(AkunPublikService.sha256(t) + ":%")))
                .thenReturn(List.of(baris("id_login", "abc", "npa", "21.0001", "nama_lengkap", "SITI",
                        "reset_password_token", AkunPublikService.simpanan(t, Duration.ofMinutes(60)))));
        when(encoder.encode("baru12345")).thenReturn("$2a$baru");
        assertThat(service.reset(new AkunPublikDto.Reset(t, "baru12345"), "1.1.1.1").pesan()).contains("berhasil diubah");
        verify(jdbc).update(contains("reset_password_token = null, email_confirm = 1"), eq("$2a$baru"), eq("abc"));
    }
}

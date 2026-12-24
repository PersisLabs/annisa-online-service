package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.PesertaMuktamar13Dto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 24/12/26
 * Time: 10.25
 */
@ExtendWith(MockitoExtension.class)
class KuotaMuktamar13ServiceTest {

    @Mock
    JdbcTemplate jdbc;

    KuotaMuktamar13Service service;

    static final Jwt ADMIN_PP = Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0002")
            .claim("roles", List.of("admin_pp")).claim("permissions", List.of("muktamar13.read")).build();
    static final Jwt TASYKIL_PP = Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0003")
            .claim("roles", List.of("tasykil_pp")).claim("permissions", List.of("muktamar13.read")).build();

    @BeforeEach
    void setUp() {
        service = new KuotaMuktamar13Service(jdbc);
    }

    @Test
    void ringkasanDanTerpakai() {
        when(jdbc.queryForList(contains("select kuota_peninjau from t_muktamar13_kuota"), eq(Integer.class), eq("PD"), eq("PD1"))).thenReturn(List.of(3));
        when(jdbc.queryForObject(contains("and kd_pd = ?"), eq(Integer.class), eq("peninjau"), eq("PD"), eq("PD1"))).thenReturn(5);
        var r = service.ringkasan("peninjau", "PD", "PD1");
        assertThat(r.kuota()).isEqualTo(3);
        assertThat(r.terpakai()).isEqualTo(5);
        assertThat(r.sisa()).isZero();
        // LHK dihitung nasional tanpa kode wilayah.
        when(jdbc.queryForObject(contains("where status = ? and utusan = ?"), eq(Integer.class), eq("peserta"), eq("LHK"))).thenReturn(4);
        assertThat(service.terpakai("peserta", "LHK", "LHK")).isEqualTo(4);
        assertThat(service.untuk("peserta", "PC", "")).isZero();
        assertThat(service.terpakai("peserta", "PJ", "X")).isZero();
    }

    @Test
    void hanyaSuperadminDanAdminPpYangBolehUbah() {
        var req = new PesertaMuktamar13Dto.UbahKuota(List.of(new PesertaMuktamar13Dto.NilaiKuota("LHK", "LHK", 6, 0)));
        assertThatThrownBy(() -> service.ubah(TASYKIL_PP, req)).hasMessageContaining("tidak memiliki akses");
        verifyNoInteractions(jdbc);
        assertThat(KuotaMuktamar13Service.bisaUbah(ADMIN_PP)).isTrue();
    }

    @Test
    void nilaiDiLuarRentangDitolak() {
        assertThatThrownBy(() -> service.ubah(ADMIN_PP, new PesertaMuktamar13Dto.UbahKuota(List.of(new PesertaMuktamar13Dto.NilaiKuota("PW", "PW1", 1000, 0)))))
                .hasMessageContaining("Kuota harus berupa angka 0–999.");
        assertThatThrownBy(() -> service.ubah(ADMIN_PP, new PesertaMuktamar13Dto.UbahKuota(List.of(new PesertaMuktamar13Dto.NilaiKuota("PW", "PW1", null, 0)))))
                .hasMessageContaining("Kuota harus");
    }

    @Test
    @SuppressWarnings("unchecked")
    void ubahMemperbaruiMembuatDanMelewatiKodeAsing() {
        when(jdbc.queryForList("select kd_pw from t_pw", String.class)).thenReturn(List.of("PW1"));
        when(jdbc.query(contains("select kuota_peserta, kuota_peninjau"), any(RowMapper.class), eq("PW"), eq("PW1"))).thenReturn(List.of(new int[]{2, 1}));
        when(jdbc.query(contains("select kuota_peserta, kuota_peninjau"), any(RowMapper.class), eq("LHK"), eq("LHK"))).thenReturn(List.of());
        var hasil = service.ubah(ADMIN_PP, new PesertaMuktamar13Dto.UbahKuota(List.of(
                new PesertaMuktamar13Dto.NilaiKuota("PW", "PW1", 4, 1),
                new PesertaMuktamar13Dto.NilaiKuota("PW", "ASING", 9, 9),
                new PesertaMuktamar13Dto.NilaiKuota("LHK", "LHK", 6, 0))));
        assertThat(hasil.jumlah()).isEqualTo(2);
        assertThat(hasil.pesan()).isEqualTo("2 kuota wilayah berhasil diperbarui.");
        verify(jdbc).update(startsWith("update t_muktamar13_kuota"), eq(4), eq(1), eq("PW"), eq("PW1"));
        verify(jdbc).update(startsWith("insert into t_muktamar13_kuota"), eq("LHK"), eq("LHK"), eq(6), eq(0));
        verify(jdbc, never()).update(startsWith("insert into t_muktamar13_kuota"), eq("PW"), eq("ASING"), any(), any());
    }
}

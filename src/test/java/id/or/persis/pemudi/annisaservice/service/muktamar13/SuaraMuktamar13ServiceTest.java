package id.or.persis.pemudi.annisaservice.service.muktamar13;

import id.or.persis.pemudi.annisaservice.dto.muktamar13.SuaraMuktamar13Dto;
import id.or.persis.pemudi.annisaservice.service.anggota.StorageService;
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
import static org.mockito.ArgumentMatchers.anyString;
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
 * Time: 11.16
 */
@ExtendWith(MockitoExtension.class)
class SuaraMuktamar13ServiceTest {

    @Mock
    JdbcTemplate jdbc;

    @Mock
    StorageService storage;

    SuaraMuktamar13Service service;

    static final Jwt PANITIA = Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0100")
            .claim("roles", List.of("tasykil_pp")).claim("permissions", List.of("muktamar13.suara")).build();
    static final Jwt ANGGOTA = Jwt.withTokenValue("t").header("alg", "HS256").subject("21.0101")
            .claim("roles", List.of("anggota")).claim("permissions", List.of("muktamar13.read")).build();

    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};

    @BeforeEach
    void setUp() {
        service = new SuaraMuktamar13Service(jdbc, storage);
    }

    static SuaraMuktamar13Service.Baris k(long id, Integer urut, String nama, int suara) {
        return new SuaraMuktamar13Service.Baris(id, urut, nama, null, suara, null);
    }

    @Test
    void hasilMenghitungPersenUnggulDanSeri() {
        var h = SuaraMuktamar13Service.hasil(List.of(k(1, 1, "Calon Satu", 2), k(2, 2, "Calon Dua", 1), k(3, null, "ABSTAIN", 0)));
        assertThat(h.total()).isEqualTo(3);
        assertThat(h.jumlahKandidat()).isEqualTo(3);
        assertThat(h.unggul()).isEqualTo("1. Calon Satu");
        assertThat(h.seri()).isFalse();
        assertThat(h.kandidat()).extracting(SuaraMuktamar13Dto.Kandidat::persen).containsExactly(66.7, 33.3, 0.0);
        assertThat(h.kandidat()).extracting(SuaraMuktamar13Dto.Kandidat::label).containsExactly("1. Calon Satu", "2. Calon Dua", "ABSTAIN");
        assertThat(h.kandidat().getFirst().unggul()).isTrue();

        var seri = SuaraMuktamar13Service.hasil(List.of(k(1, 1, "A", 4), k(2, 2, "B", 4)));
        assertThat(seri.unggul()).isNull();
        assertThat(seri.seri()).isTrue();

        var kosong = SuaraMuktamar13Service.hasil(List.of(k(1, 1, "A", 0)));
        assertThat(kosong.unggul()).isNull();
        assertThat(kosong.seri()).isFalse();
        assertThat(kosong.kandidat().getFirst().unggul()).isFalse();
    }

    @Test
    void jenisGambarDariIsiBerkas() {
        assertThat(SuaraMuktamar13Service.jenis(PNG).tipe()).isEqualTo("image/png");
        assertThat(SuaraMuktamar13Service.jenis(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 0, 0, 0, 0, 0, 0, 0, 0}).ekstensi()).isEqualTo("jpg");
        assertThat(SuaraMuktamar13Service.jenis("RIFF0000WEBPVP8 ".getBytes()).tipe()).isEqualTo("image/webp");
        assertThat(SuaraMuktamar13Service.jenis("<svg onload=x></svg>".getBytes())).isNull();
    }

    @Test
    void hanyaPanitiaSuara() {
        assertThatThrownBy(() -> service.panel(ANGGOTA)).hasMessageContaining("tidak memiliki akses");
        assertThatThrownBy(() -> service.tambah(ANGGOTA, 1)).hasMessageContaining("tidak memiliki akses");
        verifyNoInteractions(jdbc);
    }

    @Test
    void validasiTambahKandidat() {
        assertThatThrownBy(() -> service.tambahKandidat(PANITIA, null, " ", null)).hasMessageContaining("Nama kandidat wajib diisi.");
        assertThatThrownBy(() -> service.tambahKandidat(PANITIA, "100", "Calon", null)).hasMessageContaining("No. urut harus berupa angka 1–99.");
        assertThatThrownBy(() -> service.tambahKandidat(PANITIA, "satu", "Calon", null)).hasMessageContaining("No. urut");
        assertThatThrownBy(() -> service.tambahKandidat(PANITIA, "1", "Calon", "bukan gambar!".getBytes())).hasMessageContaining("JPG, PNG, atau WEBP");
        assertThatThrownBy(() -> service.tambahKandidat(PANITIA, "1", "Calon", new byte[SuaraMuktamar13Service.MAKS_FOTO + 1]))
                .hasMessageContaining("Ukuran foto maksimal 2 MB.");
        verifyNoInteractions(storage);
        assertThat(service.tambahKandidat(PANITIA, " 3 ", " ABSTAIN ", null)).isEqualTo("Kandidat 3. ABSTAIN ditambahkan.");
        verify(jdbc).update(startsWith("insert into t_muktamar13_kandidat"), eq(3), eq("ABSTAIN"), eq((Object) null));
    }

    @Test
    void fotoKandidatDisimpanDenganKunciAcak() {
        service.tambahKandidat(PANITIA, null, "Calon", PNG);
        verify(storage).simpan(startsWith("muktamar13/kandidat/"), eq(PNG), eq("image/png"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void kurangTidakDiBawahNolDanTidakDicatat() {
        when(jdbc.query(contains("where id = ?"), any(RowMapper.class), eq(5L))).thenReturn(List.of(k(5, 1, "A", 0)));
        when(jdbc.update(contains("suara = suara - 1"), eq(5L))).thenReturn(0);
        service.kurang(PANITIA, 5);
        verify(jdbc, never()).update(startsWith("insert into t_muktamar13_suara_log"), any(), any(), anyString(), any(), anyString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void tambahSuaraDicatatOlehPetugas() {
        when(jdbc.query(contains("where id = ?"), any(RowMapper.class), eq(5L))).thenReturn(List.of(k(5, 1, "A", 0)), List.of(k(5, 1, "A", 1)));
        service.tambah(PANITIA, 5);
        verify(jdbc).update(contains("suara = suara + 1"), eq(5L));
        verify(jdbc).update(startsWith("insert into t_muktamar13_suara_log"), eq(5L), eq("1. A"), eq("tambah"), eq(1), eq("21.0100"));
    }

    @Test
    void resetButuhKonfirmasi() {
        assertThatThrownBy(() -> service.reset(PANITIA, new SuaraMuktamar13Dto.Reset(null))).hasMessageContaining("Ketik RESET untuk");
        assertThatThrownBy(() -> service.reset(PANITIA, new SuaraMuktamar13Dto.Reset("reset"))).hasMessageContaining("huruf besar");
        assertThat(service.reset(PANITIA, new SuaraMuktamar13Dto.Reset("RESET"))).isEqualTo("Semua suara sudah dikosongkan.");
        verify(jdbc).update(startsWith("insert into t_muktamar13_suara_log"), eq((Object) null), eq((Object) null), eq("reset"), eq((Object) null), eq("21.0100"));
    }
}

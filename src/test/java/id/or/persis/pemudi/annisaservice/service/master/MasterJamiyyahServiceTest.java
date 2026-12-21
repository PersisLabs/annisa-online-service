package id.or.persis.pemudi.annisaservice.service.master;

import id.or.persis.pemudi.annisaservice.dto.master.PimpinanDto;
import id.or.persis.pemudi.annisaservice.dto.master.PimpinanRequest;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Cabang;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Daerah;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Wilayah;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.repository.jamiyyah.CabangRepository;
import id.or.persis.pemudi.annisaservice.repository.jamiyyah.DaerahRepository;
import id.or.persis.pemudi.annisaservice.repository.jamiyyah.WilayahRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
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
 * Date: 22/12/26
 * Time: 06.10
 */
class MasterJamiyyahServiceTest {

    private static final LocalDate TGL = LocalDate.of(2020, 1, 15);

    private WilayahRepository pwRepo;
    private DaerahRepository pdRepo;
    private CabangRepository pcRepo;
    private AnggotaRepository anggotaRepo;
    private MasterJamiyyahService service;

    private static Wilayah pw(String kode, String nama) {
        Wilayah w = new Wilayah();
        w.setKdPw(kode);
        w.setNamaWilayah(nama);
        w.setDiresmikan(TGL);
        return w;
    }

    private static Daerah pd(String kode, String nama, String kdPw) {
        Daerah d = new Daerah();
        d.setKdPd(kode);
        d.setNamaPd(nama);
        d.setKdPw(kdPw);
        d.setDiresmikan(TGL);
        return d;
    }

    private static Cabang pc(String kode, String nama, String kdPd) {
        Cabang c = new Cabang();
        c.setKdPc(kode);
        c.setNamaPc(nama);
        c.setKdPd(kdPd);
        c.setDiresmikan(TGL);
        return c;
    }

    @BeforeEach
    void setUp() {
        pwRepo = mock(WilayahRepository.class);
        pdRepo = mock(DaerahRepository.class);
        pcRepo = mock(CabangRepository.class);
        anggotaRepo = mock(AnggotaRepository.class);
        service = new MasterJamiyyahService(pwRepo, pdRepo, pcRepo, anggotaRepo);
        when(pwRepo.findAll()).thenReturn(List.of(pw("PW002", "Jawa Timur"), pw("PW001", "Jawa Barat")));
        when(pdRepo.findAll()).thenReturn(List.of(pd("PD001", "Kota Bandung", "PW001"), pd("PD002", "Garut", "PW001"),
                pd("PD009", "Surabaya", "PW002")));
        when(pcRepo.findAll()).thenReturn(List.of(pc("PC001", "Andir", "PD001"), pc("PC002", "Cianjur", "PD009"),
                pc("PC099", "Yatim", "PD404")));
        when(anggotaRepo.hitungAktifPerPw()).thenReturn(List.<Object[]>of(new Object[]{"PW001", 7L}));
        when(anggotaRepo.hitungAktifPerPd()).thenReturn(List.<Object[]>of(new Object[]{"PD001", 5L}));
        when(anggotaRepo.hitungAktifPerPc()).thenReturn(List.<Object[]>of(new Object[]{"PC001", 3L}));
    }

    @Test
    void daftarPwUrutNamaDenganJumlahPdDanAnggota() {
        List<PimpinanDto> list = service.list(Jenjang.PW, null, null);
        assertThat(list).extracting(PimpinanDto::kode).containsExactly("PW001", "PW002");
        assertThat(list.getFirst().jumlahBawah()).isEqualTo(2);
        assertThat(list.getFirst().jumlahAnggota()).isEqualTo(7);
        assertThat(list.get(1).jumlahAnggota()).isZero();
    }

    @Test
    void daftarPdDisaringPwDanBerisiNamaPw() {
        List<PimpinanDto> list = service.list(Jenjang.PD, "pw001", null);
        assertThat(list).extracting(PimpinanDto::kode).containsExactly("PD002", "PD001");
        assertThat(list).allSatisfy(p -> assertThat(p.namaPw()).isEqualTo("Jawa Barat"));
        assertThat(list.get(1).jumlahBawah()).isEqualTo(1);
    }

    @Test
    void daftarPcMenurunkanPwDariPdDanTetapMenampilkanPcYatim() {
        List<PimpinanDto> semua = service.list(Jenjang.PC, null, null);
        assertThat(semua).hasSize(3);
        PimpinanDto cianjur = semua.stream().filter(p -> p.kode().equals("PC002")).findFirst().orElseThrow();
        assertThat(cianjur.kdPw()).isEqualTo("PW002");
        assertThat(cianjur.namaPd()).isEqualTo("Surabaya");
        PimpinanDto yatim = semua.stream().filter(p -> p.kode().equals("PC099")).findFirst().orElseThrow();
        assertThat(yatim.kdPw()).isNull();
        assertThat(yatim.namaPd()).isNull();

        assertThat(service.list(Jenjang.PC, "PW001", null)).extracting(PimpinanDto::kode).containsExactly("PC001");
        assertThat(service.list(Jenjang.PC, null, "PD009")).extracting(PimpinanDto::kode).containsExactly("PC002");
    }

    @Test
    void getTidakAda404() {
        assertThatThrownBy(() -> service.get(Jenjang.PD, "PD777"))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void tambahKodeDipakai409() {
        when(pwRepo.existsById("PW001")).thenReturn(true);
        assertThatThrownBy(() -> service.create(Jenjang.PW, new PimpinanRequest(" pw001 ", "X", TGL, null, null)))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(pwRepo, never()).save(any());
    }

    @Test
    void tambahPdTanpaPwAtauPwTidakAda400() {
        assertThatThrownBy(() -> service.create(Jenjang.PD, new PimpinanRequest("PD100", "Baru", TGL, " ", null)))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        when(pwRepo.findById("PW404")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(Jenjang.PD, new PimpinanRequest("PD100", "Baru", TGL, "PW404", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("PW404");
        verify(pdRepo, never()).save(any());
    }

    @Test
    void tambahPcMenyimpanKodeHurufBesarDanInduk() {
        when(pdRepo.findById("PD001")).thenReturn(Optional.of(pd("PD001", "Kota Bandung", "PW001")));
        when(pcRepo.save(any(Cabang.class))).thenAnswer(inv -> inv.getArgument(0));
        when(pcRepo.findAll()).thenReturn(List.of(pc("PC100", "Baru", "PD001")));
        PimpinanDto hasil = service.create(Jenjang.PC, new PimpinanRequest("pc100", " Baru ", TGL, null, "PD001"));
        assertThat(hasil.kode()).isEqualTo("PC100");
        assertThat(hasil.kdPw()).isEqualTo("PW001");
        verify(pcRepo).save(any(Cabang.class));
    }

    @Test
    void ubahKodeDitolak400() {
        assertThatThrownBy(() -> service.update(Jenjang.PW, "PW001", new PimpinanRequest("PW009", "X", TGL, null, null)))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void ubahNamaPw() {
        Wilayah w = pw("PW002", "Jawa Timur");
        when(pwRepo.findById("PW002")).thenReturn(Optional.of(w));
        service.update(Jenjang.PW, "PW002", new PimpinanRequest("PW002", "Jatim ", TGL, null, null));
        assertThat(w.getNamaWilayah()).isEqualTo("Jatim");
        verify(pwRepo).save(w);
    }

    @Test
    void hapusPwYangMasihPunyaPd409() {
        assertThatThrownBy(() -> service.delete(Jenjang.PW, "PW001"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("2 PD");
        verify(pwRepo, never()).deleteById(any());
    }

    @Test
    void hapusPcYangMasihDipakaiAnggota409() {
        when(anggotaRepo.countByPcKdPc("PC002")).thenReturn(4L);
        assertThatThrownBy(() -> service.delete(Jenjang.PC, "PC002"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("4 data anggota");
        verify(pcRepo, never()).deleteById(any());
    }

    @Test
    void hapusPcBebasBerhasil() {
        service.delete(Jenjang.PC, "PC002");
        verify(pcRepo).deleteById("PC002");
        verify(pcRepo).flush();
    }

    @Test
    void hapusDitolakForeignKeyLainMenjadi409() {
        doThrow(new DataIntegrityViolationException("fk")).when(pcRepo).flush();
        assertThatThrownBy(() -> service.delete(Jenjang.PC, "PC002"))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void jenjangTidakDikenal404() {
        assertThatThrownBy(() -> Jenjang.dari("pj"))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThat(Jenjang.dari("pd").izin("update")).isEqualTo("masterpd.update");
    }
}

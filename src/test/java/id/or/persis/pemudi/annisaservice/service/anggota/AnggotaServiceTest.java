package id.or.persis.pemudi.annisaservice.service.anggota;

import id.or.persis.pemudi.annisaservice.config.WhatsAppConfig;
import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaDto;
import id.or.persis.pemudi.annisaservice.dto.anggota.AnggotaRequestDto;
import id.or.persis.pemudi.annisaservice.dto.auth.CakupanWilayah;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.DesaDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KabupatenDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KecamatanDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.MasterPendidikanDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.ProvinsiDto;
import id.or.persis.pemudi.annisaservice.entity.anggota.Anggota;
import id.or.persis.pemudi.annisaservice.entity.anggota.Login;
import id.or.persis.pemudi.annisaservice.entity.anggota.MasterPendidikan;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.GolDarah;
import id.or.persis.pemudi.annisaservice.entity.anggota.enumerations.StatusAktif;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Cabang;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Daerah;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Desa;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Kabupaten;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Kecamatan;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Provinsi;
import id.or.persis.pemudi.annisaservice.entity.jamiyyah.Wilayah;
import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import id.or.persis.pemudi.annisaservice.repository.anggota.AnggotaRepository;
import id.or.persis.pemudi.annisaservice.request.CabangRequest;
import id.or.persis.pemudi.annisaservice.service.infaq.JedaInfaqService;
import id.or.persis.pemudi.annisaservice.service.HelperUtilService;
import id.or.persis.pemudi.annisaservice.service.jamiyyah.CabangService;
import id.or.persis.pemudi.annisaservice.service.jamiyyah.DaerahService;
import id.or.persis.pemudi.annisaservice.service.jamiyyah.WilayahService;
import id.or.persis.pemudi.annisaservice.service.mail.MailService;
import id.or.persis.pemudi.annisaservice.service.whatsapp.WhatsAppService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.Jwt;

import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.endsWith;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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
 * Time: 06.17
 */
@ExtendWith(MockitoExtension.class)
class AnggotaServiceTest {

    @Mock
    AnggotaRepository repo;
    @Mock
    CakupanAnggota cakupan;
    @Mock
    HelperUtilService helper;
    @Mock
    WilayahService wilayahService;
    @Mock
    CabangService cabangService;
    @Mock
    DaerahService daerahService;
    @Mock
    LoginService loginService;
    @Mock
    MailService mailService;
    @Mock
    StorageService storageService;
    @Mock
    WhatsAppService whatsAppService;
    @Mock
    WhatsAppConfig whatsAppConfig;
    @Mock
    JedaInfaqService jedaInfaqService;
    @InjectMocks
    AnggotaService service;

    private static final CakupanWilayah PC002 = CakupanWilayah.builder().tingkat("PC").pw("PW001").pd("PD001").pc("PC002").build();

    private static Jwt jwt(String npa, List<String> roles, List<String> permissions) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject(npa)
                .claim("roles", roles).claim("permissions", permissions).build();
    }

    private static Jwt adminPc() {
        return jwt("21.0002", List.of("admin_pc"), List.of("anggota.create", "anggota.read_pc", "anggota.update_pc", "anggota.delete"));
    }

    private static Anggota anggota(String id, String npa, String pc) {
        Anggota a = new Anggota();
        a.setId(id);
        a.setNpa(npa);
        a.setNama("Siti Contoh");
        a.setTempat("Bandung");
        a.setTanggalLahir(LocalDate.of(2000, 1, 2));
        a.setStatusMerital(StatusMerital.SINGLE);
        a.setPekerjaan("Mahasiswi");
        a.setGolDarah(GolDarah.O);
        a.setEmail("siti@example.com");
        a.setNoTelpon("0811");
        a.setAlamat("Jl. Contoh");
        a.setProvinsi(Provinsi.builder().id("32").build());
        a.setKabupaten(Kabupaten.builder().id("3204").build());
        a.setKecamatan(Kecamatan.builder().id("3204161").build());
        a.setDesa(Desa.builder().id("3204161001").build());
        a.setJenjangPendidikan(new MasterPendidikan());
        a.setPw(Wilayah.builder().kdPw("PW001").build());
        a.setPd(Daerah.builder().kdPd("PD001").kdPw("PW001").build());
        a.setPc(Cabang.builder().kdPc(pc).kdPd("PD001").build());
        a.setStatusAktif(StatusAktif.ACTIVE);
        return a;
    }

    private AnggotaRequestDto lengkap(String npa) {
        AnggotaRequestDto r = new AnggotaRequestDto();
        r.setNpa(npa);
        r.setNama("Aisyah Contoh");
        r.setTempat("Garut");
        r.setTanggalLahir(LocalDate.of(2001, 3, 4));
        r.setStatusMerital("SINGLE");
        r.setPekerjaan("Guru");
        r.setGolDarah("A");
        r.setEmail("aisyah@example.com");
        r.setNoTelpon("0812");
        r.setAlamat("Jl. Uji");
        r.setProvinsi(ProvinsiDto.builder().id("32").build());
        r.setKabupaten(KabupatenDto.builder().id("3204").build());
        r.setKecamatan(KecamatanDto.builder().id("3204161").build());
        r.setDesa(DesaDto.builder().id("3204161001").build());
        r.setJenjangPendidikan(MasterPendidikanDto.builder().id(14).build());
        r.setPc(CabangRequest.builder().kdPc("PC002").build());
        return r;
    }

    private void stubReferensi() {
        when(helper.getProvinsiById("32")).thenReturn(Provinsi.builder().id("32").build());
        when(helper.getKabupatenById("3204")).thenReturn(Kabupaten.builder().id("3204").build());
        when(helper.getKecamatanById("3204161")).thenReturn(Kecamatan.builder().id("3204161").build());
        when(helper.getDesaByid("3204161001")).thenReturn(Desa.builder().id("3204161001").build());
        when(helper.getMasterPendidikanById(14)).thenReturn(new MasterPendidikan());
        when(cabangService.getByKodeCabang("PC002")).thenReturn(Cabang.builder().kdPc("PC002").kdPd("PD001").build());
        when(daerahService.getByKodeDaerah("PD001")).thenReturn(Daerah.builder().kdPd("PD001").kdPw("PW001").build());
        when(wilayahService.getByKodeWilayah("PW001")).thenReturn(Wilayah.builder().kdPw("PW001").build());
    }

    private static void ditolak(Runnable r, HttpStatus status, String pesan) {
        assertThatThrownBy(r::run).isInstanceOf(BusinessException.class).satisfies(e -> {
            BusinessException be = (BusinessException) e;
            assertThat(be.getHttpStatus()).isEqualTo(status);
            assertThat(be.getMessage()).contains(pesan);
        });
    }

    @Test
    void unggahFotoDiolahJadiJpegDanFotoLamaDihapus() throws Exception {
        Anggota a = anggota("a1", "24.0001", "PC002");
        a.setNama("Fulanah/Uji");
        a.setFoto("anggota_lama.png");
        when(repo.findByNpaAndDeletedAtIsNull("24.0001")).thenReturn(Optional.of(a));
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(400, 300, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.io.ByteArrayOutputStream png = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(img, "png", png);

        service.uploadFotoAngotaByNpa("24.0001", new MockMultipartFile("file", "../../etc/x.png", "image/png", png.toByteArray()));

        org.mockito.ArgumentCaptor<String> kunci = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.ArgumentCaptor<byte[]> isi = org.mockito.ArgumentCaptor.forClass(byte[].class);
        verify(storageService).simpan(kunci.capture(), isi.capture(), eq("image/jpeg"));
        assertThat(kunci.getValue()).startsWith("images/anggota/anggota_update_FulanahUji_").endsWith(".jpg");
        java.awt.image.BufferedImage hasil = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(isi.getValue()));
        assertThat(hasil.getWidth() * 4).isEqualTo(hasil.getHeight() * 3);
        assertThat(a.getFoto()).isEqualTo(kunci.getValue().substring("images/anggota/".length()));
        verify(storageService).deleteFile("images/anggota/anggota_lama.png");
    }

    @Test
    void unggahBukanGambarDitolak() {
        Anggota a = anggota("a1", "24.0001", "PC002");
        when(repo.findByNpaAndDeletedAtIsNull("24.0001")).thenReturn(Optional.of(a));
        assertThatThrownBy(() -> service.uploadFotoAngotaByNpa("24.0001",
                new MockMultipartFile("file", "x.png", "image/png", "bukan gambar".getBytes())))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode()).isEqualTo("FOTO_TIDAK_VALID"));
        verify(storageService, never()).simpan(anyString(), any(), anyString());
    }

    @Test
    void fotoDibacaDariPathLaravelDenganCadanganFolderWilayahLama() {
        Anggota a = anggota("a1", "24.0001", "PC002");
        a.setFoto("anggota_Fulanah_01012026_101010.png");
        a.setNamaPj("An-Nur");
        when(repo.findByNpaAndDeletedAtIsNull("24.0001")).thenReturn(Optional.of(a));
        when(storageService.downloadFile("images/anggota/anggota_Fulanah_01012026_101010.png")).thenReturn(new byte[]{1});
        assertThat((byte[]) service.downloadFotoAngotaByNpa("24.0001").get("data")).containsExactly(1);

        when(storageService.downloadFile("images/anggota/anggota_Fulanah_01012026_101010.png"))
                .thenThrow(NoSuchKeyException.builder().message("x").build());
        when(storageService.downloadFile(endsWith("/An-Nur/anggota_Fulanah_01012026_101010.png"))).thenReturn(new byte[]{2});
        assertThat((byte[]) service.downloadFotoAngotaByNpa("24.0001").get("data")).containsExactly(2);
    }

    @Test
    void fotoYangTidakAdaMenjadi404BukanGalatServer() {
        Anggota a = anggota("a1", "24.0001", "PC002");
        a.setFoto("hilang.png");
        when(repo.findByNpaAndDeletedAtIsNull("24.0001")).thenReturn(Optional.of(a));
        when(storageService.downloadFile(anyString())).thenThrow(NoSuchKeyException.builder().message("x").build());
        assertThatThrownBy(() -> service.downloadFotoAngotaByNpa("24.0001"))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getErrorCode()).isEqualTo("BERKAS_TIDAK_ADA"));
    }

    @Test
    void daftarTanpaIzinBacaDitolak() {
        ditolak(() -> service.daftar(jwt("24.0001", List.of("anggota"), List.of()), null, null),
                HttpStatus.FORBIDDEN, "tidak memiliki akses");
    }

    @Test
    void detailDataSendiriTanpaIzinBoleh() {
        when(repo.findByNpaAndDeletedAtIsNull("24.0001")).thenReturn(Optional.of(anggota("a1", "24.0001", "PC002")));
        AnggotaDto dto = service.detail(jwt("24.0001", List.of("anggota"), List.of()), "24.0001");
        assertThat(dto.getId()).isEqualTo("a1");
        assertThat(dto.getPc().getKdPc()).isEqualTo("PC002");
        verify(cakupan, never()).dari(any());
    }

    @Test
    void detailDiLuarCakupanDitolak() {
        when(repo.findByNpaAndDeletedAtIsNull("24.0009")).thenReturn(Optional.of(anggota("a9", "24.0009", "PC009")));
        when(cakupan.dari(any())).thenReturn(PC002);
        ditolak(() -> service.detail(adminPc(), "24.0009"), HttpStatus.FORBIDDEN, "di luar cakupan");
    }

    @Test
    void tambahNpaFormatSalah400() {
        AnggotaRequestDto r = lengkap("24-1");
        ditolak(() -> service.tambah(adminPc(), r), HttpStatus.BAD_REQUEST, "Format NPA");
    }

    @Test
    void tambahNpaSudahAda409() {
        when(repo.findByNpa("24.0001")).thenReturn(Optional.of(anggota("a1", "24.0001", "PC002")));
        ditolak(() -> service.tambah(adminPc(), lengkap("24.0001")), HttpStatus.CONFLICT, "sudah dipakai");
    }

    @Test
    void tambahNpaDiTempatSampah409() {
        Anggota terhapus = anggota("a1", "24.0001", "PC002");
        terhapus.setDeletedAt(LocalDateTime.now());
        when(repo.findByNpa("24.0001")).thenReturn(Optional.of(terhapus));
        ditolak(() -> service.tambah(adminPc(), lengkap("24.0001")), HttpStatus.CONFLICT, "tempat sampah");
    }

    @Test
    void tambahDataKurangMenyebutSemuaKolom() {
        AnggotaRequestDto r = new AnggotaRequestDto();
        r.setNpa("24.0100");
        r.setEmail("x@example.com");
        when(repo.findByNpa("24.0100")).thenReturn(Optional.empty());
        ditolak(() -> service.tambah(adminPc(), r), HttpStatus.BAD_REQUEST, "nama, tempat lahir, tanggal lahir");
    }

    @Test
    void tambahMenurunkanPdPwDariPcDanMenyimpan() {
        when(repo.findByNpa("24.0100")).thenReturn(Optional.empty());
        stubReferensi();
        when(cakupan.dari(any())).thenReturn(PC002);
        when(loginService.getUserByNpa("21.0002")).thenReturn(Login.builder().idLogin("L1").build());
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        AnggotaDto dto = service.tambah(adminPc(), lengkap("24.0100"));

        assertThat(dto.getPw().getKdPw()).isEqualTo("PW001");
        assertThat(dto.getPd().getKdPd()).isEqualTo("PD001");
        assertThat(dto.getStatusAktif()).isEqualTo(StatusAktif.ACTIVE);
        assertThat(dto.getJenisKeanggotaan()).isEqualTo(JenisKeanggotaan.BIASA);
        assertThat(dto.getFoto()).isEqualTo("default.png");
    }

    @Test
    void tambahMengisiTanggalMulaiInfaqDariBulanRegDate() {
        when(repo.findByNpa("24.0100")).thenReturn(Optional.empty());
        stubReferensi();
        when(cakupan.dari(any())).thenReturn(PC002);
        when(loginService.getUserByNpa("21.0002")).thenReturn(Login.builder().idLogin("L1").build());
        ArgumentCaptor<Anggota> simpan = ArgumentCaptor.forClass(Anggota.class);
        when(repo.save(simpan.capture())).thenAnswer(i -> i.getArgument(0));
        AnggotaRequestDto r = lengkap("24.0100");
        r.setRegDate(LocalDateTime.of(2027, 3, 15, 9, 30));

        service.tambah(adminPc(), r);

        assertThat(simpan.getValue().getTanggalMulaiInfaq()).isEqualTo(LocalDate.of(2027, 3, 1));
        verify(jedaInfaqService, never()).mulaiJeda(any(), any(), any(), any());
    }

    @Test
    void ubahStatusMencatatPerubahanJedaInfaq() {
        Anggota a = anggota("a1", "24.0001", "PC002");
        a.setTanggalMulaiInfaq(LocalDate.of(2027, 1, 1));
        when(repo.findById("a1")).thenReturn(Optional.of(a));
        when(cakupan.dari(any())).thenReturn(PC002);
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        AnggotaRequestDto r = new AnggotaRequestDto();
        r.setStatusAktif("MENINGGAL");

        service.ubah(adminPc(), "a1", r);

        verify(jedaInfaqService).statusBerubah("a1", LocalDate.of(2027, 1, 1), StatusAktif.ACTIVE, StatusAktif.MENINGGAL, "21.0002");
    }

    @Test
    void bendaharaBolehMelihatFotoDalamCakupanTapiTidakMengganti() {
        when(repo.findByNpaAndDeletedAtIsNull("24.0001")).thenReturn(Optional.of(anggota("a1", "24.0001", "PC002")));
        when(cakupan.dari(any())).thenReturn(PC002);
        Jwt bendahara = jwt("21.0002", List.of("bendahara_pc"), List.of("infaq.read"));
        service.wajibAksesFoto(bendahara, "24.0001", false);
        ditolak(() -> service.wajibAksesFoto(bendahara, "24.0001", true), HttpStatus.FORBIDDEN, "tidak memiliki akses");
    }

    @Test
    void ubahNpaDitolak() {
        when(repo.findById("a1")).thenReturn(Optional.of(anggota("a1", "24.0001", "PC002")));
        when(cakupan.dari(any())).thenReturn(PC002);
        AnggotaRequestDto r = new AnggotaRequestDto();
        r.setNpa("24.0002");
        ditolak(() -> service.ubah(adminPc(), "a1", r), HttpStatus.BAD_REQUEST, "NPA tidak dapat diubah");
    }

    @Test
    void ubahMemindahkanKeLuarCakupanDitolak() {
        when(repo.findById("a1")).thenReturn(Optional.of(anggota("a1", "24.0001", "PC002")));
        when(cakupan.dari(any())).thenReturn(PC002);
        when(cabangService.getByKodeCabang("PC009")).thenReturn(Cabang.builder().kdPc("PC009").kdPd("PD001").build());
        when(daerahService.getByKodeDaerah("PD001")).thenReturn(Daerah.builder().kdPd("PD001").kdPw("PW001").build());
        when(wilayahService.getByKodeWilayah("PW001")).thenReturn(Wilayah.builder().kdPw("PW001").build());
        AnggotaRequestDto r = new AnggotaRequestDto();
        r.setPc(CabangRequest.builder().kdPc("PC009").build());
        ditolak(() -> service.ubah(adminPc(), "a1", r), HttpStatus.FORBIDDEN, "di luar cakupan");
        verify(repo, never()).save(any());
    }

    @Test
    void ubahSendiriMengabaikanFieldPengurus() {
        Anggota a = anggota("a1", "24.0001", "PC002");
        when(repo.findByNpaAndDeletedAtIsNull("24.0001")).thenReturn(Optional.of(a));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        AnggotaRequestDto r = new AnggotaRequestDto();
        r.setNpa("24.0001");
        r.setPekerjaan("Dosen");
        r.setStatusAktif("MENINGGAL");
        r.setPc(CabangRequest.builder().kdPc("PC009").build());

        AnggotaDto dto = service.ubahDiriSendiri(jwt("24.0001", List.of("anggota"), List.of()), "24.0001", r);

        assertThat(dto.getPekerjaan()).isEqualTo("Dosen");
        assertThat(dto.getStatusAktif()).isEqualTo(StatusAktif.ACTIVE);
        assertThat(dto.getPc().getKdPc()).isEqualTo("PC002");
    }

    @Test
    void ubahSendiriUntukNpaLainDitolak() {
        ditolak(() -> service.ubahDiriSendiri(jwt("24.0001", List.of("anggota"), List.of()), "24.0002",
                new AnggotaRequestDto()), HttpStatus.FORBIDDEN, "tidak memiliki akses");
    }

    @Test
    void hapusDataSendiriDitolak() {
        when(repo.findByNpaAndDeletedAtIsNull("21.0002")).thenReturn(Optional.of(anggota("a2", "21.0002", "PC002")));
        when(cakupan.dari(any())).thenReturn(PC002);
        ditolak(() -> service.hapusByNpa(adminPc(), "21.0002"), HttpStatus.BAD_REQUEST, "data keanggotaan sendiri");
    }

    @Test
    void hapusPermanenHarusDariTempatSampah() {
        when(repo.findById("a1")).thenReturn(Optional.of(anggota("a1", "24.0001", "PC002")));
        ditolak(() -> service.hapusPermanen(adminPc(), "a1"), HttpStatus.CONFLICT, "tidak ada di tempat sampah");
    }

    @Test
    void hapusPermanenYangMasihDipakai409() {
        Anggota a = anggota("a1", "24.0001", "PC002");
        a.setDeletedAt(LocalDateTime.now());
        when(repo.findById("a1")).thenReturn(Optional.of(a));
        when(cakupan.dari(any())).thenReturn(PC002);
        doThrow(new DataIntegrityViolationException("fk")).when(repo).flush();
        ditolak(() -> service.hapusPermanen(adminPc(), "a1"), HttpStatus.CONFLICT, "masih dipakai");
    }

    @Test
    void parsingStatusMenerimaNamaEnumDanLabelLama() {
        assertThat(AnggotaService.statusAktif("MUTASI_KE_PERSISTRI")).isEqualTo(StatusAktif.MUTASI_KE_PERSISTRI);
        assertThat(AnggotaService.statusAktif("Non Aktif")).isEqualTo(StatusAktif.NON_ACTIVE);
        assertThat(AnggotaService.statusAktif("Belum Heregistrasi")).isEqualTo(StatusAktif.TIDAK_HEREGISTRASI);
        assertThat(AnggotaService.statusMerital("duda")).isEqualTo(StatusMerital.JANDA);
        assertThat(AnggotaService.jenisKeanggotaan("Kehormatan")).isEqualTo(JenisKeanggotaan.KEHORMATAN);
        ditolak(() -> AnggotaService.golDarah("Z"), HttpStatus.BAD_REQUEST, "golongan darah");
    }
}

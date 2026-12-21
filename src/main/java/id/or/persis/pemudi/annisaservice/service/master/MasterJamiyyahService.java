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
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.text.Collator;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 22/12/26
 * Time: 05.55
 */
/**
 * Master pimpinan PW/PD/PC (t_pw, t_pd, t_pc), pengganti PwController, PDaerahController & PcController Laravel.
 * Kode tidak dapat diubah karena dirujuk FK anggota, monografi, dan performa.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MasterJamiyyahService {

    private static final Comparator<PimpinanDto> URUT_NAMA = Comparator.comparing(
            (PimpinanDto p) -> p.nama() == null ? "" : p.nama(), Collator.getInstance(Locale.of("id", "ID")))
            .thenComparing(PimpinanDto::kode);

    private final WilayahRepository wilayahRepository;
    private final DaerahRepository daerahRepository;
    private final CabangRepository cabangRepository;
    private final AnggotaRepository anggotaRepository;

    /** Daftar pimpinan satu jenjang; PD bisa disaring per PW, PC per PW dan/atau PD. */
    @Transactional(readOnly = true)
    public List<PimpinanDto> list(Jenjang jenjang, String kdPw, String kdPd) {
        Map<String, Wilayah> pw = wilayahRepository.findAll().stream().collect(Collectors.toMap(Wilayah::getKdPw, Function.identity()));
        List<Daerah> semuaPd = daerahRepository.findAll();
        Map<String, Daerah> pd = semuaPd.stream().collect(Collectors.toMap(Daerah::getKdPd, Function.identity()));
        String fPw = bersih(kdPw);
        String fPd = bersih(kdPd);
        return switch (jenjang) {
            case PW -> {
                Map<String, Long> anggota = hitung(anggotaRepository.hitungAktifPerPw());
                Map<String, Long> bawah = semuaPd.stream().filter(d -> d.getKdPw() != null)
                        .collect(Collectors.groupingBy(Daerah::getKdPw, Collectors.counting()));
                yield pw.values().stream()
                        .map(w -> new PimpinanDto("PW", w.getKdPw(), w.getNamaWilayah(), w.getDiresmikan(), null, null, null, null,
                                bawah.getOrDefault(w.getKdPw(), 0L), anggota.getOrDefault(w.getKdPw(), 0L)))
                        .sorted(URUT_NAMA).toList();
            }
            case PD -> {
                Map<String, Long> anggota = hitung(anggotaRepository.hitungAktifPerPd());
                Map<String, Long> bawah = cabangRepository.findAll().stream().filter(c -> c.getKdPd() != null)
                        .collect(Collectors.groupingBy(Cabang::getKdPd, Collectors.counting()));
                yield semuaPd.stream()
                        .filter(d -> fPw == null || fPw.equalsIgnoreCase(d.getKdPw()))
                        .map(d -> new PimpinanDto("PD", d.getKdPd(), d.getNamaPd(), d.getDiresmikan(), d.getKdPw(), namaPw(pw, d.getKdPw()),
                                null, null, bawah.getOrDefault(d.getKdPd(), 0L), anggota.getOrDefault(d.getKdPd(), 0L)))
                        .sorted(URUT_NAMA).toList();
            }
            case PC -> {
                Map<String, Long> anggota = hitung(anggotaRepository.hitungAktifPerPc());
                yield cabangRepository.findAll().stream()
                        .map(c -> {
                            Daerah induk = c.getKdPd() == null ? null : pd.get(c.getKdPd());
                            String kodePw = induk == null ? null : induk.getKdPw();
                            return new PimpinanDto("PC", c.getKdPc(), c.getNamaPc(), c.getDiresmikan(), kodePw, namaPw(pw, kodePw),
                                    c.getKdPd(), induk == null ? null : induk.getNamaPd(), 0L, anggota.getOrDefault(c.getKdPc(), 0L));
                        })
                        .filter(p -> fPw == null || fPw.equalsIgnoreCase(p.kdPw()))
                        .filter(p -> fPd == null || fPd.equalsIgnoreCase(p.kdPd()))
                        .sorted(URUT_NAMA).toList();
            }
        };
    }

    @Transactional(readOnly = true)
    public PimpinanDto get(Jenjang jenjang, String kode) {
        String k = kode.trim();
        return list(jenjang, null, null).stream().filter(p -> p.kode().equalsIgnoreCase(k)).findFirst()
                .orElseThrow(() -> tidakAda(jenjang, k));
    }

    public PimpinanDto create(Jenjang jenjang, PimpinanRequest req) {
        String kode = req.kode().trim().toUpperCase(Locale.ROOT);
        String nama = req.nama().trim();
        boolean ada = switch (jenjang) {
            case PW -> wilayahRepository.existsById(kode);
            case PD -> daerahRepository.existsById(kode);
            case PC -> cabangRepository.existsById(kode);
        };
        if (ada) {
            throw new BusinessException(HttpStatus.CONFLICT, "DUPLICATE", "Kode " + kode + " sudah dipakai " + jenjang.label() + " lain.");
        }
        switch (jenjang) {
            case PW -> {
                Wilayah w = new Wilayah();
                w.setKdPw(kode);
                w.setNamaWilayah(nama);
                w.setDiresmikan(req.diresmikan());
                wilayahRepository.save(w);
            }
            case PD -> {
                Daerah d = new Daerah();
                d.setKdPd(kode);
                d.setNamaPd(nama);
                d.setDiresmikan(req.diresmikan());
                d.setKdPw(indukPw(req.kdPw()));
                daerahRepository.save(d);
            }
            case PC -> {
                Cabang c = new Cabang();
                c.setKdPc(kode);
                c.setNamaPc(nama);
                c.setDiresmikan(req.diresmikan());
                c.setKdPd(indukPd(req.kdPd()));
                cabangRepository.save(c);
            }
        }
        return get(jenjang, kode);
    }

    public PimpinanDto update(Jenjang jenjang, String kode, PimpinanRequest req) {
        String k = kode.trim();
        if (!req.kode().trim().equalsIgnoreCase(k)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "KODE_TETAP",
                    "Kode " + jenjang.label() + " tidak dapat diubah karena sudah dirujuk data anggota.");
        }
        String nama = req.nama().trim();
        switch (jenjang) {
            case PW -> {
                Wilayah w = wilayahRepository.findById(k).orElseThrow(() -> tidakAda(jenjang, k));
                w.setNamaWilayah(nama);
                w.setDiresmikan(req.diresmikan());
                wilayahRepository.save(w);
            }
            case PD -> {
                Daerah d = daerahRepository.findById(k).orElseThrow(() -> tidakAda(jenjang, k));
                d.setNamaPd(nama);
                d.setDiresmikan(req.diresmikan());
                d.setKdPw(indukPw(req.kdPw()));
                daerahRepository.save(d);
            }
            case PC -> {
                Cabang c = cabangRepository.findById(k).orElseThrow(() -> tidakAda(jenjang, k));
                c.setNamaPc(nama);
                c.setDiresmikan(req.diresmikan());
                c.setKdPd(indukPd(req.kdPd()));
                cabangRepository.save(c);
            }
        }
        return get(jenjang, k);
    }

    /** Hapus permanen (seperti Laravel), ditolak bila masih punya pimpinan di bawahnya atau anggota. */
    public void delete(Jenjang jenjang, String kode) {
        String k = kode.trim();
        PimpinanDto p = get(jenjang, k);
        if (p.jumlahBawah() > 0) {
            String bawah = jenjang == Jenjang.PW ? "PD" : "PC";
            throw new BusinessException(HttpStatus.CONFLICT, "MASIH_DIPAKAI",
                    "Afwan, " + jenjang.label() + " " + p.nama() + " masih memiliki " + p.jumlahBawah() + " " + bawah + ". Pindahkan atau hapus dulu.");
        }
        long anggota = switch (jenjang) {
            case PW -> anggotaRepository.countByPwKdPw(p.kode());
            case PD -> anggotaRepository.countByPdKdPd(p.kode());
            case PC -> anggotaRepository.countByPcKdPc(p.kode());
        };
        if (anggota > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "MASIH_DIPAKAI",
                    "Afwan, " + jenjang.label() + " " + p.nama() + " masih dipakai " + anggota + " data anggota.");
        }
        try {
            switch (jenjang) {
                case PW -> {
                    wilayahRepository.deleteById(p.kode());
                    wilayahRepository.flush();
                }
                case PD -> {
                    daerahRepository.deleteById(p.kode());
                    daerahRepository.flush();
                }
                case PC -> {
                    cabangRepository.deleteById(p.kode());
                    cabangRepository.flush();
                }
            }
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(HttpStatus.CONFLICT, "MASIH_DIPAKAI",
                    "Afwan, " + jenjang.label() + " " + p.nama() + " masih dipakai data monografi/performa/kejamiyyahan.");
        }
    }

    private String indukPw(String kdPw) {
        String k = bersih(kdPw);
        if (k == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INDUK_WAJIB", "PW induk wajib dipilih.");
        }
        return wilayahRepository.findById(k).map(Wilayah::getKdPw)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "INDUK_TIDAK_ADA", "PW " + k + " tidak ditemukan."));
    }

    private String indukPd(String kdPd) {
        String k = bersih(kdPd);
        if (k == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INDUK_WAJIB", "PD induk wajib dipilih.");
        }
        return daerahRepository.findById(k).map(Daerah::getKdPd)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "INDUK_TIDAK_ADA", "PD " + k + " tidak ditemukan."));
    }

    private static BusinessException tidakAda(Jenjang jenjang, String kode) {
        return new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", jenjang.label() + " " + kode + " tidak ditemukan.");
    }

    private static String namaPw(Map<String, Wilayah> pw, String kdPw) {
        Wilayah w = kdPw == null ? null : pw.get(kdPw);
        return w == null ? null : w.getNamaWilayah();
    }

    private static String bersih(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }

    private static Map<String, Long> hitung(List<Object[]> rows) {
        Map<String, Long> m = new HashMap<>();
        for (Object[] r : rows) {
            if (r[0] != null) {
                m.put(String.valueOf(r[0]), ((Number) r[1]).longValue());
            }
        }
        return m;
    }
}

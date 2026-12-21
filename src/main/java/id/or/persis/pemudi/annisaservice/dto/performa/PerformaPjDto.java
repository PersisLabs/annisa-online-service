package id.or.persis.pemudi.annisaservice.dto.performa;

import id.or.persis.pemudi.annisaservice.dto.QuestionDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.DesaDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KabupatenDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KecamatanDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.ProvinsiDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.WilayahDto;
import id.or.persis.pemudi.annisaservice.request.CabangRequest;
import id.or.persis.pemudi.annisaservice.request.DaerahRequest;
import jakarta.persistence.Id;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 05.08
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class PerformaPjDto extends QuestionDto {
    @Id
    private Long id;

    private String kodePj;

    private String namaPj;

    private CabangRequest cabang;

    private DaerahRequest daerah;

    private WilayahDto wilayah;

    private String alamat;

    private String ketuaPj;

    private String noHp;

    private ProvinsiDto provinsi;

    private KabupatenDto kabupaten;

    private KecamatanDto kecamatan;

    private DesaDto desa;
}

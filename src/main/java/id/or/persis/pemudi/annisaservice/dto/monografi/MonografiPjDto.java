package id.or.persis.pemudi.annisaservice.dto.monografi;

import id.or.persis.pemudi.annisaservice.dto.jamiyyah.DesaDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KabupatenDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.KecamatanDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.ProvinsiDto;
import id.or.persis.pemudi.annisaservice.dto.jamiyyah.WilayahDto;
import id.or.persis.pemudi.annisaservice.request.CabangRequest;
import id.or.persis.pemudi.annisaservice.request.DaerahRequest;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 04.53
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MonografiPjDto {

    private Long id;

    private String kodePj;

    private String namaPj;

    private CabangRequest kdPc;

    private DaerahRequest kdPd;

    private WilayahDto kdPw;

    private ProvinsiDto provinsi;

    private KabupatenDto kabupaten;

    private KecamatanDto kecamatan;

    private DesaDto desa;

    private double latitude;

    private double longitude;

    private String email;

    private String noTelpon;

    private String alamat;

    private String luas;

    private String bwTimur;

    private String bwBarat;

    private String bwSelatan;

    private String bwUtara;

    private String jarakProvinsi;

    private String jarakKabupaten;

    private String photo;

}

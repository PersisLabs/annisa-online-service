package id.or.persis.pemudi.annisaservice;

import com.github.javafaker.Faker;

import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-service
 * User: hendisantika
 * Link: s.id/hendisantika
 * Email: hendisantika@yahoo.co.id
 * Telegram : @hendisantika34
 * Date: 09/10/25
 * Time: 12.30
 * To change this template use File | Settings | File Templates.
 */
public class FakerDataGenerator {

    private static final Faker faker = new Faker(new Locale("id", "ID"));
    private static final Random random = new Random();
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Indonesian Muslim Female Names
    private static final String[] INDONESIAN_FEMALE_MUSLIM_NAMES = {
            "Siti", "Nur", "Fatimah", "Aisyah", "Khadijah", "Aminah", "Maryam", "Zainab", "Hafsah", "Hafizah",
            "Nadhira", "Salma", "Zahra", "Nabila", "Safira", "Shakila", "Aliya", "Amira", "Laila", "Rahmah",
            "Syifa", "Qonita", "Hanifah", "Latifah", "Nurjanah", "Ramlah", "Ruqayyah", "Asma", "Sakinah", "Halimah",
            "Hajar", "Jamilah", "Karimah", "Latifa", "Mahirah", "Naima", "Qonita", "Rahma", "Salwa", "Sumayyah",
            "Ummu", "Wardah", "Yasmin", "Zakiah", "Azizah", "Badriyah", "Fadhilah", "Ghina", "Husna", "Ilma"
    };

    private static final String[] INDONESIAN_FEMALE_MUSLIM_LAST_NAMES = {
            "Rahman", "Rahim", "Hakim", "Aziz", "Karim", "Latif", "Majid", "Hamid", "Salam", "Malik",
            "Hadi", "Basir", "Alim", "Rashid", "Taqwa", "Iman", "Ihsan", "Haq", "Nasir", "Matin"
    };

    private static final String[] PW_CODES = {"PW001", "PW002", "PW003", "PW004", "PW005", "PW006", "PW007", "PW008", "PW009", "PW010", "PW011"};
    private static final String[] PD_CODES = {"PD001", "PD002", "PD003", "PD004", "PD005", "PD006", "PD007", "PD008", "PD009"};
    private static final String[] PC_CODES = {"PC001", "PC002", "PC003", "PC004", "PC005", "PC006", "PC007", "PC008", "PC009", "PC010"};
    private static final String[] PROVINSI_IDS = {"11", "12", "31", "32", "33", "34", "35", "36", "51", "71", "72", "73"};
    private static final String[] KABUPATEN_IDS = {"11.01", "11.02", "12.01", "31.01", "32.01", "32.02", "33.01", "35.01"};
    private static final String[] KECAMATAN_IDS = {"11.01.01", "11.01.02", "12.01.01", "31.01.01", "32.01.01", "32.02.01", "33.01.01", "35.01.01"};
    private static final String[] GOL_DARAH = {"A", "B", "AB", "O"};
    private static final String[] STATUS_MERITAL = {"SINGLE", "MENIKAH", "JANDA"};
    private static final String[] JENIS_KEANGGOTAAN = {"BIASA", "TERSIAR"};
    private static final String[] STATUS_AKTIF = {"ACTIVE", "NON-ACTIVE", "TIDAK HEREGISTRASI", "MUTASI KE PERSISTRI", "MENINGGAL", "MENGUNDURKAN DIRI"};
    private static final String[] PEKERJAAN = {
            "Guru", "Dosen", "Pegawai Negeri", "Karyawan Swasta", "Wiraswasta", "Dokter", "Perawat", "Bidan",
            "Apoteker", "Pengusaha", "Pedagang", "Petani", "Ibu Rumah Tangga", "Mahasiswa", "Pelajar"
    };

    static void main(String[] args) {
        try {
            generateFakerData(2000);
            System.out.println("Successfully generated 2000 Anggota fake data!");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void generateFakerData(int count) throws IOException {
        String fileName = "src/main/resources/db/migration/V38_09102025_1230__INSERT_2K_FAKER_ANGGOTA_DATA.sql";
        FileWriter writer = new FileWriter(fileName);

        writer.write("-- Faker Data for Anggota - 2000 Muslim Female Members\n");
        writer.write("-- Generated on: " + LocalDate.now() + "\n\n");

        for (int i = 0; i < count; i++) {
            String id = UUID.randomUUID().toString().replace("-", "").substring(0, 32);
            // Generate NPA in format XX.YYYY where XX is 20-25 and YYYY is 0001-9999
            int prefix = 20 + (i / 10000); // Distribute across 20-25
            int suffix = (i % 10000) + 1;  // 1-10000 for each prefix
            String npa = String.format("%02d.%04d", Math.min(prefix, 25), suffix);
            String nama = generateIndonesianMuslimFemaleName();
            String tempat = faker.address().cityName();
            LocalDate tanggalLahir = generateBirthDate();
            String statusMerital = STATUS_MERITAL[random.nextInt(STATUS_MERITAL.length)];
            String pekerjaan = PEKERJAAN[random.nextInt(PEKERJAAN.length)];
            String pw = PW_CODES[random.nextInt(PW_CODES.length)];
            String pd = PD_CODES[random.nextInt(PD_CODES.length)];
            String pc = PC_CODES[random.nextInt(PC_CODES.length)];
            String pj = String.format("PJ%03d", random.nextInt(100));
            String namaPj = "Jamiyyah " + faker.address().cityName();
            String provinsi = PROVINSI_IDS[random.nextInt(PROVINSI_IDS.length)];
            String kota = KABUPATEN_IDS[random.nextInt(KABUPATEN_IDS.length)];
            String kecamatan = KECAMATAN_IDS[random.nextInt(KECAMATAN_IDS.length)];
            String desa = faker.address().streetName();
            String golDarah = GOL_DARAH[random.nextInt(GOL_DARAH.length)];
            String email = generateEmail(nama);
            String noTelpon = generatePhoneNumber();
            String noTelpon2 = generatePhoneNumber();
            String nik = String.format("%016d", Math.abs(random.nextLong() % 10000000000000000L));
            String kk = String.format("%016d", Math.abs(random.nextLong() % 10000000000000000L));
            String alamat = faker.address().fullAddress();
            String jenisKeanggotaan = JENIS_KEANGGOTAAN[random.nextInt(JENIS_KEANGGOTAAN.length)];
            String statusAktif = "ACTIVE"; // Most members should be active
            String foto = "default-female.jpg";
            int idOtonom = random.nextInt(5) + 1;
            LocalDate masaAktifKta = LocalDate.now().plusYears(1);
            LocalDate regDate = LocalDate.now().minusDays(random.nextInt(365 * 3));
            int pendidikanTerakhir = random.nextInt(16) + 1;
            int levelPkp = random.nextInt(5) + 1;

            String sql = String.format(
                    "INSERT INTO t_anggota (id_anggota, npa, nama_lengkap, tempat_lahir, tanggal_lahir, status_merital, " +
                            "pekerjaan, pw, pd, pc, pj, nama_pj, provinsi, kota, kecamatan, desa, gol_darah, email, " +
                            "no_telpon, no_telpon2, nik, kk, ktp_image, alamat, jenis_keanggotaan, status_aktif, foto, " +
                            "id_otonom, masa_aktif_kta, reg_date, last_updated, created_by, created_date, deleted_at, " +
                            "pendidikan_terakhir, level_pkp, updated_by) VALUES " +
                            "('%s', '%s', '%s', '%s', '%s', '%s', '%s', '%s', '%s', '%s', '%s', '%s', '%s', '%s', '%s', " +
                            "'%s', '%s', '%s', '%s', '%s', '%s', '%s', NULL, '%s', '%s', '%s', '%s', %d, '%s', '%s', " +
                            "'%s', 'system', '%s', NULL, %d, %d, 'system');\n",
                    id, npa, nama, tempat, tanggalLahir.format(dateFormatter), statusMerital, pekerjaan,
                    pw, pd, pc, pj, namaPj, provinsi, kota, kecamatan, desa, golDarah, email, noTelpon,
                    noTelpon2, nik, kk, alamat.replace("'", "''"), jenisKeanggotaan, statusAktif, foto,
                    idOtonom, masaAktifKta.format(dateFormatter), regDate.format(dateFormatter) + " 00:00:00",
                    regDate.format(dateFormatter) + " 00:00:00", regDate.format(dateFormatter) + " 00:00:00",
                    pendidikanTerakhir, levelPkp
            );

            writer.write(sql);
        }

        writer.close();
    }

    private static String generateIndonesianMuslimFemaleName() {
        String firstName = INDONESIAN_FEMALE_MUSLIM_NAMES[random.nextInt(INDONESIAN_FEMALE_MUSLIM_NAMES.length)];
        String middleName = INDONESIAN_FEMALE_MUSLIM_NAMES[random.nextInt(INDONESIAN_FEMALE_MUSLIM_NAMES.length)];
        String lastName = INDONESIAN_FEMALE_MUSLIM_LAST_NAMES[random.nextInt(INDONESIAN_FEMALE_MUSLIM_LAST_NAMES.length)];

        // Randomly decide format
        int format = random.nextInt(3);
        return switch (format) {
            case 0 -> firstName + " " + lastName;
            case 1 -> firstName + " " + middleName + " " + lastName;
            default -> firstName + " " + middleName;
        };
    }

    private static LocalDate generateBirthDate() {
        // Generate age between 17 and 35 years old
        int age = random.nextInt(19) + 17;
        return LocalDate.now().minusYears(age).minusDays(random.nextInt(365));
    }

    private static String generateEmail(String nama) {
        String cleanName = nama.toLowerCase()
                .replace(" ", ".")
                .replace("'", "");
        String[] domains = {"gmail.com", "yahoo.com", "outlook.com", "pemudi.persis.or.id"};
        return cleanName + random.nextInt(999) + "@" + domains[random.nextInt(domains.length)];
    }

    private static String generatePhoneNumber() {
        // Indonesian phone numbers
        String[] prefixes = {"0812", "0813", "0821", "0822", "0851", "0852", "0853", "0895", "0896", "0897", "0898"};
        return prefixes[random.nextInt(prefixes.length)] + String.format("%08d", random.nextInt(100000000));
    }
}

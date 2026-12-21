package id.or.persis.pemudi.annisaservice.util.converter;

import jakarta.persistence.AttributeConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Created by IntelliJ IDEA.
 * Project : annisa-online-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 21/12/26
 * Time: 09.06
 */
/**
 * Pemetaan enum Java &lt;-&gt; kolom enum/varchar MySQL yang toleran terhadap variasi nilai di database.
 * <p>
 * Database produksi (aplikasi Laravel lama) dan skema Flyway menyimpan nilai yang berbeda untuk konstanta yang sama,
 * mis. {@code NON ACTIVE} / {@code NON-ACTIVE} / {@code NON_ACTIVE}, {@code Ayah} / {@code AYAH}, {@code AB+} / {@code AB }.
 * {@code @Enumerated(EnumType.STRING)} hanya mengenali {@code name()} persis, sehingga membaca data produksi gagal.
 * <ul>
 *     <li>Membaca: huruf besar/kecil, spasi, tanda hubung, underscore, dan simbol lain diabaikan; nilai kosong atau
 *     {@code -} menjadi {@code null}; nilai tak dikenal dicatat sebagai peringatan dan menjadi {@code null}.</li>
 *     <li>Menulis: selalu memakai format produksi dari {@link #toDatabase(Enum)}.</li>
 * </ul>
 */
public abstract class DbEnumConverter<E extends Enum<E>> implements AttributeConverter<E, String> {

    private static final Logger log = LoggerFactory.getLogger(DbEnumConverter.class);

    private final Class<E> type;
    private final Function<E, String> toDatabase;
    private final Map<String, E> lookup;

    protected DbEnumConverter(Class<E> type, Function<E, String> toDatabase) {
        this(type, toDatabase, Collections.emptyMap());
    }

    /**
     * @param aliases nilai lain di database yang berarti konstanta tertentu (kunci dinormalisasi otomatis)
     */
    protected DbEnumConverter(Class<E> type, Function<E, String> toDatabase, Map<String, E> aliases) {
        this.type = type;
        this.toDatabase = toDatabase;
        Map<String, E> map = new HashMap<>();
        for (E e : type.getEnumConstants()) {
            map.put(normalize(e.name()), e);
            map.put(normalize(toDatabase.apply(e)), e);
        }
        aliases.forEach((k, v) -> map.put(normalize(k), v));
        this.lookup = Map.copyOf(map);
    }

    /** Huruf besar, semua karakter selain huruf/angka menjadi satu underscore, tanpa underscore di tepi. */
    static String normalize(String value) {
        return value.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
    }

    @Override
    public String convertToDatabaseColumn(E attribute) {
        return attribute == null ? null : toDatabase.apply(attribute);
    }

    @Override
    public E convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        String key = normalize(dbData);
        if (key.isEmpty()) {
            return null;
        }
        E value = lookup.get(key);
        if (value == null) {
            log.warn("Nilai '{}' tidak dikenali untuk {}; dibaca sebagai null", dbData, type.getSimpleName());
        }
        return value;
    }

    /** Format produksi: konstanta dengan underscore menjadi spasi, mis. {@code NON_ACTIVE} -&gt; {@code NON ACTIVE}. */
    protected static String spaced(Enum<?> e) {
        return e.name().replace('_', ' ');
    }

    /** Format produksi huruf judul, mis. {@code NON_FORMAL} -&gt; {@code Non Formal}. */
    protected static String titled(Enum<?> e) {
        StringBuilder sb = new StringBuilder();
        for (String word : e.name().toLowerCase(Locale.ROOT).split("_")) {
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return sb.toString();
    }
}

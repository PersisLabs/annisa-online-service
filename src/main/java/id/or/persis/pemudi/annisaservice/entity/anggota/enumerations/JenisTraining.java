package id.or.persis.pemudi.annisaservice.entity.anggota.enumerations;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Locale;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 14/04/21
 * Time: 09.51
 */
public enum JenisTraining {
    /** Disimpan sebagai {@code Training Pemuda}. */
    TRAINING_PEMUDA,
    /** Disimpan sebagai {@code Training Luar Pemuda}. */
    TRAINING_LUAR_PEMUDA;

    /** Menerima {@code TRAINING PEMUDA}, {@code Training Pemuda}, maupun {@code TRAINING_PEMUDA} dari JSON. */
    @JsonCreator
    public static JenisTraining fromJson(String value) {
        return value == null || value.isBlank() ? null
                : valueOf(value.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_"));
    }
}

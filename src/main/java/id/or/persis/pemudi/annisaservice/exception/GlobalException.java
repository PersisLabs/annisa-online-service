package id.or.persis.pemudi.annisaservice.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.nio.file.AccessDeniedException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 04.25
 */
@ControllerAdvice
@Log4j2
public class GlobalException extends ResponseEntityExceptionHandler {

    public static final String ROOT_CAUSE = "\n rootCause : ";

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Object> handleBusinessException(BusinessException ex) {

        log.error("\n errorCode : " + ex.getErrorCode() + "\n errorMessage :" + ex.getMessage());

        ApiError apiError = new ApiError(
                LocalDateTime.now(),
                ex.getHttpStatus(),
                ex.getHttpStatus().getReasonPhrase().concat(" Data"),
                null,
                Collections.singletonList(ex.getMessage()));

        return ResponseEntityBuilder.build(apiError);

    }


    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {

        log.error(ROOT_CAUSE, ex);

        List<String> errors = new ArrayList<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.add(error.getField() + ": " + error.getDefaultMessage());
        }

        ApiError apiError = new ApiError(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST,
                "Validation Failed",
                null,
                errors);

        return ResponseEntityBuilder.build(apiError);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        Throwable mostSpecificCause = ex.getMostSpecificCause();

        log.error(ROOT_CAUSE, ex);

        List<String> errors = new ArrayList<>();

        // Check if it's an InvalidFormatException (e.g., wrong enum value)
        if (mostSpecificCause instanceof InvalidFormatException ife) {
            String fieldName = ife.getPath().stream()
                    .map(ref -> ref.getFieldName())
                    .collect(Collectors.joining("."));

            String targetType = ife.getTargetType().getSimpleName();
            String value = ife.getValue() != null ? ife.getValue().toString() : "null";

            errors.add(String.format("Field '%s': Invalid value '%s' for type %s",
                    fieldName, value, targetType));
        } else {
            errors.add("Malformed JSON: " + mostSpecificCause.getMessage());
        }

        ApiError apiError = new ApiError(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST,
                "Invalid Request Content",
                null,
                errors);

        return ResponseEntityBuilder.build(apiError);
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex, HttpHeaders headers,
                                                                          HttpStatusCode status, WebRequest request) {
        log.warn("Unggahan terlalu besar: {}", ex.getMessage());
        ApiError err = new ApiError(LocalDateTime.now(), HttpStatus.PAYLOAD_TOO_LARGE, "Payload Too Large", null,
                Collections.singletonList("Ukuran berkas melebihi batas 10 MB."));
        return ResponseEntityBuilder.build(err);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Object> handleConstraintViolationException(Exception ex) {

        log.error(ROOT_CAUSE, ex);

        ApiError err = new ApiError(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST,
                "Constraint Violation",
                null,
                Collections.singletonList(ex.getMessage()));

        return ResponseEntityBuilder.build(err);
    }

    @ExceptionHandler(value = {AccessDeniedException.class})
    protected ResponseEntity<Object> handleAccessDeniedException(AccessDeniedException ex) {

        log.error(ROOT_CAUSE, ex);

        ApiError apiError = new ApiError(LocalDateTime.now(),
                HttpStatus.FORBIDDEN,
                "Access Denied",
                null,
                Collections.singletonList(ex.getMessage())
        );

        return ResponseEntityBuilder.build(apiError);
    }


    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {

        log.error(ROOT_CAUSE, ex);

        ApiError apiError = new ApiError(LocalDateTime.now(),
                HttpStatus.BAD_REQUEST,
                "Missing Parameters",
                null,
                Collections.singletonList("Parameter '" + ex.getParameterName() + "' (" + ex.getParameterType() + ") is required but missing")
        );

        return ResponseEntityBuilder.build(apiError);
    }

    @ExceptionHandler({Exception.class})
    public ResponseEntity<Object> handleAll(Exception ex) {

        log.error(ROOT_CAUSE, ex);

        ApiError apiError = new ApiError(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST,
                "Error occurred",
                null,
                Collections.singletonList(ex.getLocalizedMessage()));

        return ResponseEntityBuilder.build(apiError);

    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    protected ResponseEntity<Object> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.error(ROOT_CAUSE, ex);

        ApiError err = new ApiError(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST,
                "Mismatch Type",
                null,
                Collections.singletonList(ex.getMessage()));

        return ResponseEntityBuilder.build(err);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        StringBuilder builder = new StringBuilder();
        builder.append(ex.getContentType());
        builder.append(" media type is not supported. Supported media types are ");
        ex.getSupportedMediaTypes().forEach(t -> builder.append(t).append(", "));

        ApiError apiError = new ApiError(
                LocalDateTime.now(),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Unsupported Media Type",
                null,
                Collections.singletonList(builder.toString()));

        return ResponseEntityBuilder.build(apiError);

    }

    @ExceptionHandler(value = {SdkClientException.class, S3Exception.class, NoSuchKeyException.class})
    protected ResponseEntity<Object> handleAmazonException(Exception ex) {
        log.error(ROOT_CAUSE, ex);

        String errorMessage = ex.getMessage();
        if (ex instanceof NoSuchKeyException) {
            errorMessage = "FILE NOT FOUND";
        } else if (ex instanceof S3Exception) {
            errorMessage = "S3 ERROR: " + errorMessage;
        }

        ApiError err = new ApiError(
                LocalDateTime.now(),
                HttpStatus.INTERNAL_SERVER_ERROR,
                "ERROR ",
                null,
                Collections.singletonList(errorMessage));

        return ResponseEntityBuilder.build(err);
    }
}

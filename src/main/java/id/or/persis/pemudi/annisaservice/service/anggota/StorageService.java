package id.or.persis.pemudi.annisaservice.service.anggota;

import id.or.persis.pemudi.annisaservice.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CopyObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Created by IntelliJ IDEA.
 * Project : Annisa Service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Date: 13/04/21
 * Time: 11.43
 * Updated to use AWS SDK v2 on 2023
 */
@Service
@Slf4j
public class StorageService {
    public static final String EMPTY_STRING = "";
    private static final List<String> contentTypes = Arrays.asList("image/png", "image/jpeg", "image/gif");
    private final S3Client s3Client;
    @Value("${application.bucket.name:}")
    private String bucketName;

    public StorageService(@org.springframework.beans.factory.annotation.Autowired(required = false) S3Client s3Client) {
        this.s3Client = s3Client;
        if (s3Client == null) {
            log.warn("S3Client not configured - file storage operations will not be available");
        }
    }

    private void ensureS3ClientAvailable() {
        if (s3Client == null) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "S3_NOT_CONFIGURED", "S3 storage is not configured. Please provide AWS credentials.");
        }
    }

    public String uploadFile(MultipartFile file, String fileName) {
        ensureS3ClientAvailable();
        validateFileType(file);
        File fileObj = convertMultiPartFileToFile(file);

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(fileName)
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromFile(fileObj));
        fileObj.delete();
        return file.getOriginalFilename();
    }

    private void validateFileType(MultipartFile file) {
        String fileContentType = file.getContentType();
        if (!contentTypes.contains(fileContentType)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ONLY_IMAGE_TYPE_ARE_ALLOWED", "ONLY IMAGE TYPE ARE " +
                    "ALLOWED");
        }
    }

    private File convertMultiPartFileToFile(MultipartFile file) {
        File convertedFile = new File(Objects.requireNonNull(file.getOriginalFilename()));
        try (FileOutputStream fos = new FileOutputStream(convertedFile)) {
            fos.write(file.getBytes());
        } catch (IOException e) {
            log.error("Error converting multipartFile to file", e);
        }
        return convertedFile;
    }

    /** Simpan isi apa adanya (tanpa validasi tipe gambar) ke kunci tertentu. */
    public void simpan(String kunci, byte[] isi, String tipe) {
        ensureS3ClientAvailable();
        s3Client.putObject(PutObjectRequest.builder().bucket(bucketName).key(kunci).contentType(tipe).build(),
                RequestBody.fromBytes(isi));
    }

    public byte[] downloadFile(String fileName) {
        ensureS3ClientAvailable();
        byte[] content = null;

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(fileName)
                .build();

        ResponseInputStream<GetObjectResponse> response = s3Client.getObject(getObjectRequest);

        try (InputStream inputStream = response) {
            content = inputStream.readAllBytes();
        } catch (IOException e) {
            log.error("Error downloading file from S3", e);
        }

        return content;
    }

    public String moveFile(String source, String destination) {
        ensureS3ClientAvailable();
        ListObjectsRequest listObjectsRequest = ListObjectsRequest.builder()
                .bucket(bucketName)
                .prefix(EMPTY_STRING)
                .build();

        ListObjectsResponse objectListing = s3Client.listObjects(listObjectsRequest);

        objectListing.contents().forEach(s3Object -> {
            CopyObjectRequest copyObjectRequest = CopyObjectRequest.builder()
                    .sourceBucket(source)
                    .sourceKey(s3Object.key())
                    .destinationBucket(destination)
                    .destinationKey(s3Object.key())
                    .build();

            s3Client.copyObject(copyObjectRequest);
        });

        return EMPTY_STRING;
    }

    public String deleteFile(String fileName) {
        ensureS3ClientAvailable();
        DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(fileName)
                .build();

        s3Client.deleteObject(deleteObjectRequest);
        return fileName;
    }

    public String getUriEndPoint(String fileName) {
        return "http://" + bucketName + ".s3.amazonaws.com/" + fileName;
    }
}

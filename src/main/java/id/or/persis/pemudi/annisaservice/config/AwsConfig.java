package id.or.persis.pemudi.annisaservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * AWS Configuration for S3Client
 * Created to replace the deprecated AmazonS3 client with the new AWS SDK v2 S3Client
 * S3Client bean is only created when AWS credentials are provided
 */
@Configuration
public class AwsConfig {

    @Value("${cloud.aws.access-key:${aws.access-key:}}")
    private String accessKey;

    @Value("${cloud.aws.access-secret:${aws.access-secret:}}")
    private String secretKey;

    @Value("${cloud.aws.region.static:${aws.region:ap-southeast-1}}")
    private String region;

    @Bean
    @ConditionalOnProperty(name = {"cloud.aws.access-key", "aws.access-key"}, matchIfMissing = false)
    public S3Client s3Client() {
        // Only create if credentials are provided
        if (accessKey == null || accessKey.trim().isEmpty() ||
                secretKey == null || secretKey.trim().isEmpty()) {
            throw new IllegalStateException("AWS credentials are required but not provided");
        }

        AwsBasicCredentials awsCredentials = AwsBasicCredentials.create(accessKey, secretKey);

        return S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(awsCredentials))
                .build();
    }
}

package id.or.persis.pemudi.annisaservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.util.StringUtils;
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

    /** Opsional: endpoint S3-kompatibel (mis. MinIO lokal untuk uji), memakai path-style. */
    @Value("${aws.endpoint:}")
    private String endpoint;

    /**
     * Dibuat hanya bila kredensial terisi. Dulu memakai {@code @ConditionalOnProperty} dengan dua nama
     * (cloud.aws.access-key & aws.access-key) yang mensyaratkan keduanya ada, padahal cloud.aws.access-key
     * tidak pernah terdefinisi, sehingga S3Client tidak pernah terbentuk.
     */
    @Bean
    @Conditional(AdaKredensialAws.class)
    public S3Client s3Client() {
        // Only create if credentials are provided
        if (accessKey == null || accessKey.trim().isEmpty() ||
                secretKey == null || secretKey.trim().isEmpty()) {
            throw new IllegalStateException("AWS credentials are required but not provided");
        }

        AwsBasicCredentials awsCredentials = AwsBasicCredentials.create(accessKey, secretKey);

        var builder = S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(awsCredentials));
        if (StringUtils.hasText(endpoint)) {
            builder.endpointOverride(java.net.URI.create(endpoint.trim())).forcePathStyle(true);
        }
        return builder.build();
    }

    static class AdaKredensialAws implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            Environment env = context.getEnvironment();
            return StringUtils.hasText(env.getProperty("aws.access-key")) && StringUtils.hasText(env.getProperty("aws.access-secret"));
        }
    }
}

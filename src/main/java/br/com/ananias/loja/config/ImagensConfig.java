package br.com.ananias.loja.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.time.Duration;

@Configuration
public class ImagensConfig {

    private static final Duration LIMITE_POR_TENTATIVA = Duration.ofSeconds(2);
    private static final Duration LIMITE_TOTAL = Duration.ofSeconds(5);

    @Bean
    S3Client s3Client(ImagensProperties propriedades) {
        AwsBasicCredentials credenciais =
                AwsBasicCredentials.create(propriedades.chaveAcesso(), propriedades.chaveSecreta());
        return S3Client.builder()
                .endpointOverride(propriedades.endpoint())
                .region(Region.US_EAST_1)
                .forcePathStyle(true)
                .credentialsProvider(StaticCredentialsProvider.create(credenciais))
                .overrideConfiguration(configuracao -> configuracao
                        .apiCallAttemptTimeout(LIMITE_POR_TENTATIVA)
                        .apiCallTimeout(LIMITE_TOTAL))
                .build();
    }
}

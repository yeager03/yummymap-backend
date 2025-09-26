package com.yeager.yummymap.config;

import com.yeager.yummymap.image.ImageStorage;
import com.yeager.yummymap.image.LocalFsImageStorage;
import com.yeager.yummymap.image.StorageProperties;
import io.netty.channel.ChannelOption;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties(StorageProperties.class)
public class ImageConfig {
    @Bean
    public WebClient imageDownloadWebClient(StorageProperties storageProperties) {
        HttpClient http = HttpClient.create()
                .compress(true)
                .followRedirect(true)
                .responseTimeout(Duration.ofMillis(storageProperties.getReadTimeoutMs()))
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, storageProperties.getConnectTimeoutMs());

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(http))
                .exchangeStrategies(ExchangeStrategies.builder()
                        .codecs(cfg -> cfg.defaultCodecs().maxInMemorySize(0))
                        .build())
                .defaultHeader(HttpHeaders.USER_AGENT, "Mozilla/5.0 (Linux; Android 11; KB2005) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/89.0.4389.86 Mobile Safari/537.36")
                .build();
    }

    @Bean
    public ImageStorage imageStorage(StorageProperties storageProperties, WebClient imageDownloadWebClient) {
        return new LocalFsImageStorage(storageProperties, imageDownloadWebClient);
    }
}

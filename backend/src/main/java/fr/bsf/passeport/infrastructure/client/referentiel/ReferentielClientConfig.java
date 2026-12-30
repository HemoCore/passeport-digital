package fr.bsf.passeport.infrastructure.client.referentiel;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Clock;
import java.util.concurrent.Executor;

@Configuration
@EnableConfigurationProperties(ReferentielProperties.class)
public class ReferentielClientConfig {

    // Builder injected rather than RestClient.builder(): Spring Boot has already set the application's JSON mapper on it
    @Bean
    RestClient referentielRestClient(RestClient.Builder builder, ReferentielProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.timeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.timeout());

        return builder
                .baseUrl(properties.baseUrl().toString())
                .requestFactory(requestFactory)
                .build();
    }

    // The only SkillCatalog bean: the HTTP client is always used through the cache
    @Bean
    CachedSkillCatalog skillCatalog(@Qualifier("referentielRestClient") RestClient restClient,
                                    ReferentielProperties properties,
                                    @Qualifier("applicationTaskExecutor") Executor executor) {
        return new CachedSkillCatalog(new ReferentielSkillCatalog(restClient), properties.cacheTtl(),
                Clock.systemUTC(), executor);
    }

    @Bean
    ApplicationListener<ApplicationReadyEvent> referentielWarmUp(CachedSkillCatalog skillCatalog) {
        return event -> skillCatalog.warmUp();
    }
}
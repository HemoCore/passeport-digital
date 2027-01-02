package fr.bsf.passeport.infrastructure.client.portail;

import fr.bsf.passeport.domain.port.ExternalService;
import fr.bsf.passeport.domain.port.ProjectCatalog;
import fr.bsf.passeport.infrastructure.client.BearerTokenRelay;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration
@EnableConfigurationProperties(PortailProperties.class)
public class PortailClientConfig {

    @Bean
    RestClient portailRestClient(RestClient.Builder builder, PortailProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.timeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.timeout());

        return builder
                .baseUrl(properties.baseUrl().toString())
                .requestFactory(requestFactory)
                .requestInterceptor(new BearerTokenRelay(ExternalService.PORTAIL))
                .build();
    }

    @Bean
    ProjectCatalog projectCatalog(@Qualifier("portailRestClient") RestClient restClient) {
        return new PortailProjectCatalog(restClient);
    }
}

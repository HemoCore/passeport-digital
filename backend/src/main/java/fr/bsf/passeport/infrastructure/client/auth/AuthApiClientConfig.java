package fr.bsf.passeport.infrastructure.client.auth;

import fr.bsf.passeport.domain.port.ExternalService;
import fr.bsf.passeport.domain.port.UserDirectory;
import fr.bsf.passeport.infrastructure.client.BearerTokenRelay;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration
@EnableConfigurationProperties(AuthApiProperties.class)
public class AuthApiClientConfig {

    @Bean
    RestClient authApiRestClient(RestClient.Builder builder, AuthApiProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.timeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.timeout());

        return builder
                .baseUrl(properties.baseUrl().toString())
                .requestFactory(requestFactory)
                .requestInterceptor(new BearerTokenRelay(ExternalService.BSF_AUTH))
                .build();
    }

    @Bean
    UserDirectory userDirectory(@Qualifier("authApiRestClient") RestClient restClient) {
        return new BsfAuthUserDirectory(restClient);
    }
}

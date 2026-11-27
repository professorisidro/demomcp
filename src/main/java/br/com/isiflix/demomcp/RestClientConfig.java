package br.com.isiflix.demomcp;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient erpRestClient(
            RestClient.Builder builder,
            @Value("${erp.api.base-url}") String baseUrl) {

        return builder
                .baseUrl(baseUrl)
                .build();
    }
}
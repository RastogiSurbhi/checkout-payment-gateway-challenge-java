package com.checkout.payment.gateway.configuration;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class ApplicationConfiguration {

  @Bean
  public RestClient restClient(@Value("${bank.simulator.url}") String baseUrl) {
    SimpleClientHttpRequestFactory simpleClientHttpRequestFactory = new SimpleClientHttpRequestFactory();
    simpleClientHttpRequestFactory.setConnectTimeout(Duration.ofMillis(10000));
    simpleClientHttpRequestFactory.setReadTimeout(Duration.ofMillis(10000));

    return RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(simpleClientHttpRequestFactory)
            .build();
  }
}

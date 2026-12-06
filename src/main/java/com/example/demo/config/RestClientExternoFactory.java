package com.example.demo.config;

import java.time.Duration;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

public final class RestClientExternoFactory {

	private RestClientExternoFactory() {
	}

	public static RestClient crear(String baseUrl) {

		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();

		factory.setConnectTimeout(Duration.ofSeconds(3));
		factory.setReadTimeout(Duration.ofSeconds(5));

		return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
	}
}
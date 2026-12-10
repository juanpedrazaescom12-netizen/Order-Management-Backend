package com.example.orders.infra;

import com.example.orders.application.Ports;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.HttpClientErrorException;
import java.util.*;
import java.nio.charset.StandardCharsets;
import com.fasterxml.jackson.databind.JsonNode;

@Component
public class PubSubAdapter implements Ports.Publisher {
	
	private final RestClient http;
	private final String topic = "/v1/projects/local-orders/topics/orders",
						 sub = "/v1/projects/local-orders/subscriptions/orders-local";

	public PubSubAdapter(@Value("${pubsub.url}") String url) {
		http = RestClient.builder().baseUrl(url).build();
	}

	public void initialize() {
		try {
			http.put().uri(topic).body(Map.of()).retrieve().toBodilessEntity();
		} catch (HttpClientErrorException.Conflict ignored) {
		}
		try {
			http.put().uri(sub).body(Map.of("topic", "projects/local-orders/topics/orders", "ackDeadlineSeconds", 30))
					.retrieve().toBodilessEntity();
		} catch (HttpClientErrorException.Conflict ignored) {
		}
	}

	public void publish(String key, String json) {
		http.post().uri(topic + ":publish")
				.body(Map.of("messages",
						List.of(Map.of("data",
								Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8)), "attributes",
								Map.of("idempotencyKey", key)))))
				.retrieve().toBodilessEntity();
	}

	public JsonNode pull() {
		return http.post().uri(sub + ":pull").body(Map.of("maxMessages", 10, "returnImmediately", true)).retrieve()
				.body(JsonNode.class);
	}

	public void ack(String id) {
		http.post().uri(sub + ":acknowledge").body(Map.of("ackIds", List.of(id))).retrieve().toBodilessEntity();
	}
}

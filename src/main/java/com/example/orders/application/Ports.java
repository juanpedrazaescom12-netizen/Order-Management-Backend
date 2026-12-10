package com.example.orders.application;

import com.example.orders.domain.*;
import java.math.BigDecimal;
import java.util.*;

public final class Ports {
	
	public record Create(String sku, int quantity, BigDecimal price, String uuid, String clientId,
			String deliveryStore) {
	}

	public interface UseCases {
		Order create(Create c);

		Order get(long id);

		List<Order> search(String clientId, Status status);

		Order change(long id, Status status, long version);
	}

	public interface Repository {
		long nextId();

		void insert(Order o);

		Optional<Order> find(long id);

		List<Order> search(String clientId, Status status);

		void update(Order o, long expected);
	}

	public interface Outbox {
		void append(Events event);
	}

	public interface Publisher {
		void publish(String key, String json);
	}

	public static class Missing extends RuntimeException {
		public Missing() {
			super("Order not found");
		}
	}

	public static class Conflict extends RuntimeException {
		public Conflict() {
			super("Order was modified or UUID already exists");
		}
	}
}

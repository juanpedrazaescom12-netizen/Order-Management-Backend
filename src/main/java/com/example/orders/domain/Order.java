package com.example.orders.domain;

import java.math.BigDecimal;
import java.util.UUID;


public record Order(long id, String sku, int quantity, BigDecimal price, String uuid, String clientId, Status status,
		String deliveryStore, long version) {
	
	public Order {
		if (id < 1 || quantity < 1 || price == null || price.signum() < 0 || price.scale() > 2 || price.precision() > 18
				|| version < 0 || status == null)
			throw new DomainError("Invalid order values");
		for (String s : new String[] { sku, uuid, clientId, deliveryStore })
			if (s == null || s.isBlank())
				throw new DomainError("Required string missing");
		try {
			UUID.fromString(uuid);
		} catch (IllegalArgumentException e) {
			throw new DomainError("Invalid UUID");
		}
	}

	public BigDecimal total() {
		return price.multiply(BigDecimal.valueOf(quantity));
	}

	public Order transition(Status target) {
		if (!status.next().contains(target))
			throw new DomainError("Invalid transition: " + status + " -> " + target);
		return new Order(id, sku, quantity, price, uuid, clientId, target, deliveryStore, version + 1);
	}
}

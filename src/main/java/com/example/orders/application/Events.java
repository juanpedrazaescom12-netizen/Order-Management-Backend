package com.example.orders.application;

import com.example.orders.domain.*;
import java.time.Instant;
import java.util.*;

public record Events(String eventId, String type, String occurredAt, Long orderId, Status previousStatus, Status status,
		Long version, Map<String, Object> details) {
	
	public static Events changed(Order before, Order after) {
		return new Events(UUID.randomUUID().toString(), "StateChanged", Instant.now().toString(), after.id(),
				before == null ? null : before.status(), after.status(), after.version(), Map.of());
	}

	public static Events queried(Map<String, Object> details) {
		return new Events(UUID.randomUUID().toString(), "OrderQueried", Instant.now().toString(), null, null, null,
				null, details);
	}
}

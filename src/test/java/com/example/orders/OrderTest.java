package com.example.orders;

import com.example.orders.domain.*;
import com.example.orders.application.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderTest {
	
	Order order(Status s) {
		return new Order(1, "A", 3, new BigDecimal("2.35"), UUID.randomUUID().toString(), "c", s, "store", 0);
	}

	@Test
	void totals() {
		assertEquals(new BigDecimal("7.05"), order(Status.Created).total());
	}

	@Test
	void transitions() {
		Map<Status, Set<Status>> allowed = Map.of(Status.Created, Set.of(Status.Paid, Status.Canceled), Status.Paid,
				Set.of(Status.Forthcoming, Status.Canceled), Status.Forthcoming, Set.of(Status.Ready_Pickup),
				Status.Ready_Pickup, Set.of(Status.Delivered), Status.Delivered, Set.of(), Status.Canceled, Set.of());
		for (Status from : Status.values())
			for (Status to : Status.values()) {
				Order o = order(from);
				if (allowed.get(from).contains(to)) {
					assertEquals(to, o.transition(to).status());
					assertEquals(1, o.transition(to).version());
				} else
					assertThrows(DomainError.class, () -> o.transition(to));
			}
	}

	@Test
	void invalidValues() {
		assertThrows(DomainError.class,
				() -> new Order(1, "A", 0, BigDecimal.ONE, UUID.randomUUID().toString(), "c", Status.Created, "s", 0));
	}

	@Test
	void changePersistsBeforeEvent() {
		var repo = mock(Ports.Repository.class);
		var out = mock(Ports.Outbox.class);
		Order o = order(Status.Created);
		when(repo.find(1)).thenReturn(Optional.of(o));
		new OrderService(repo, out).change(1, Status.Paid, 0);
		var sequence = inOrder(repo, out);
		sequence.verify(repo).find(1);
		sequence.verify(repo).update(o.transition(Status.Paid), 0);
		sequence.verify(out).append(argThat(e -> e.status() == Status.Paid));
	}

	@Test
	void staleDoesNotPublish() {
		var repo = mock(Ports.Repository.class);
		var out = mock(Ports.Outbox.class);
		when(repo.find(1)).thenReturn(Optional.of(order(Status.Created)));
		assertThrows(Ports.Conflict.class, () -> new OrderService(repo, out).change(1, Status.Paid, 2));
		verifyNoInteractions(out);
	}

	@Test
	void queryAudit() {
		var repo = mock(Ports.Repository.class);
		var out = mock(Ports.Outbox.class);
		when(repo.find(1)).thenReturn(Optional.of(order(Status.Created)));
		new OrderService(repo, out).get(1);
		verify(out).append(argThat(e -> e.type().equals("OrderQueried")));
	}

	@Test
	void missing() {
		var repo = mock(Ports.Repository.class);
		var out = mock(Ports.Outbox.class);
		when(repo.find(1)).thenReturn(Optional.empty());
		assertThrows(Ports.Missing.class, () -> new OrderService(repo, out).get(1));
		verifyNoInteractions(out);
	}
}

package com.example.orders.application;

import com.example.orders.domain.*;


import java.util.*;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class OrderService implements Ports.UseCases {
	
	private static final Logger log = LogManager.getLogger(OrderService.class);
	
	private final Ports.Repository repo;
	private final Ports.Outbox outbox;

	public OrderService(Ports.Repository repo, Ports.Outbox outbox) {
		this.repo = repo;
		this.outbox = outbox;
	}

	private Order load(long id) {
		log.info(":::: Service Load operation {}", id);
		return repo.find(id).orElseThrow(Ports.Missing::new);
	}

	public Order create(Ports.Create c) {
		log.info(":::: Service Create operation {}", c);
		Order o = new Order(repo.nextId(), c.sku(), c.quantity(), c.price(), c.uuid(), c.clientId(), Status.Created,
				c.deliveryStore(), 0);
		repo.insert(o);
		outbox.append(Events.changed(null, o));
		return o;
	}

	public Order get(long id) {
		log.info(":::: Service Get operation {}", id);
		Order o = load(id);
		outbox.append(Events.queried(Map.of("id", id, "resultCount", 1)));
		return o;
	}

	public List<Order> search(String clientId, Status status) {
		log.info(":::: Service Search operation {} :: {}", clientId, status);
		var result = repo.search(clientId, status);
		Map<String, Object> d = new HashMap<>();
		if (clientId != null)
			d.put("clientId", clientId);
		if (status != null)
			d.put("status", status.name());
		d.put("resultCount", result.size());
		outbox.append(Events.queried(d));
		return result;
	}

	public Order change(long id, Status status, long version) {
		log.info(":::: Service Change operation {} :: {}", status, version);
		Order before = load(id);
		if (before.version() != version)
			throw new Ports.Conflict();
		Order after = before.transition(status);
		repo.update(after, version);
		outbox.append(Events.changed(before, after));
		return after;
	}
}

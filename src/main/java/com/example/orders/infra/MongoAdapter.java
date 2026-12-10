package com.example.orders.infra;

import com.example.orders.application.*;
import com.example.orders.domain.*;
import org.springframework.stereotype.Repository;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.bson.Document;
import org.bson.types.Decimal128;
import java.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;

@Repository
public class MongoAdapter implements Ports.Repository, Ports.Outbox {
	
	private final MongoTemplate db;
	private final ObjectMapper json;

	public MongoAdapter(MongoTemplate db, ObjectMapper json) {
		this.db = db;
		this.json = json;
	}

	public long nextId() {
		Document d = db.findAndModify(Query.query(Criteria.where("_id").is("orders")), new Update().inc("seq", 1L),
				org.springframework.data.mongodb.core.FindAndModifyOptions.options().upsert(true).returnNew(true),
				Document.class, "counters");
		return ((Number) d.get("seq")).longValue();
	}

	private Document doc(Order o) {
		return new Document("_id", o.id()).append("sku", o.sku()).append("quantity", o.quantity())
				.append("price", new Decimal128(o.price())).append("uuid", o.uuid()).append("clientId", o.clientId())
				.append("status", o.status().name()).append("deliveryStore", o.deliveryStore())
				.append("version", o.version());
	}

	private Order order(Document d) {
		return new Order(((Number) d.get("_id")).longValue(), d.getString("sku"), d.getInteger("quantity"),
				d.get("price", Decimal128.class).bigDecimalValue(), d.getString("uuid"), d.getString("clientId"),
				Status.valueOf(d.getString("status")), d.getString("deliveryStore"),
				((Number) d.get("version")).longValue());
	}

	public void insert(Order o) {
		db.insert(doc(o), "orders");
	}

	public Optional<Order> find(long id) {
		return Optional.ofNullable(db.findById(id, Document.class, "orders")).map(this::order);
	}

	public List<Order> search(String clientId, Status status) {
		Query q = new Query();
		if (clientId != null)
			q.addCriteria(Criteria.where("clientId").is(clientId));
		if (status != null)
			q.addCriteria(Criteria.where("status").is(status.name()));
		q.with(org.springframework.data.domain.Sort.by("_id"));
		return db.find(q, Document.class, "orders").stream().map(this::order).toList();
	}

	public void update(Order o, long expected) {
		var result = db.updateFirst(Query.query(Criteria.where("_id").is(o.id()).and("version").is(expected)),
				new Update().set("status", o.status().name()).set("version", o.version()), "orders");
		if (result.getMatchedCount() != 1)
			throw new Ports.Conflict();
	}

	public void append(Events e) {
		try {
			db.insert(new Document("_id", e.eventId()).append("payload", json.writeValueAsString(e))
					.append("published", false).append("createdAt", new Date()), "outbox");
		} catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
			throw new IllegalStateException(ex);
		}
	}
}

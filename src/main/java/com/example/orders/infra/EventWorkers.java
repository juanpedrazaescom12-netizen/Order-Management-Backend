package com.example.orders.infra;

import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.dao.DuplicateKeyException;
import org.bson.Document;
import org.apache.logging.log4j.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.nio.charset.StandardCharsets;

@Component
public class EventWorkers {
	
	private static final Logger log = LogManager.getLogger(EventWorkers.class);
	private final MongoTemplate db;
	private final PubSubAdapter pub;

	public EventWorkers(MongoTemplate db, PubSubAdapter pub) {
		this.db = db;
		this.pub = pub;
	}

	@Scheduled(fixedDelay = 1000, initialDelay = 3000, timeUnit = TimeUnit.MILLISECONDS)
	public void relay() {
		log.info(":::: Relay opreation ::::");
		try {
			pub.initialize();
			var q = Query.query(Criteria.where("published").is(false))
					.with(org.springframework.data.domain.Sort.by("createdAt")).limit(50);
			List<Document> listDocs = db.find(q, Document.class, "outbox");
			log.info(":::: List docs {}", listDocs);
			for (Document doc : db.find(q, Document.class, "outbox")) {
				log.info(":::: Publishing doc {} ", doc.getString("payload"));
				pub.publish(doc.getString("_id"), doc.getString("payload"));
				db.updateFirst(Query.query(Criteria.where("_id").is(doc.getString("_id"))),
						new Update().set("published", true).set("publishedAt", new Date()), "outbox");
			}
		} catch (Exception e) {
			log.warn("Outbox retry", e);
		}
	}

	@Scheduled(fixedDelay = 1500, initialDelay = 5000, timeUnit = TimeUnit.MILLISECONDS)
	public void consume() {
		log.info(":::: Consume operation ::::");
		try {
			pub.initialize();
			var response = pub.pull();
			log.info(":::: Response consume operation {}", response);
			if (response == null)
				return;
			for (var received : response.path("receivedMessages")) {
				var msg = received.path("message");
				String key = msg.path("attributes").path("idempotencyKey").asText();
				if (key.isBlank()) {
					log.error("Missing idempotency key");
					pub.ack(received.path("ackId").asText());
					continue;
				}
				String payload = new String(Base64.getDecoder().decode(msg.path("data").asText()),
						StandardCharsets.UTF_8);
				try {
					db.insert(new Document("_id", key).append("payload", payload).append("processedAt", new Date()),
							"processed");
					log.info(":: Consumed key={} payload={}", key, payload);
				} catch (DuplicateKeyException duplicate) {
					log.debug("Duplicate key={}", key);
				}
				pub.ack(received.path("ackId").asText());
			}
		} catch (Exception e) {
			log.warn("Consumer retry", e);
		}
	}
	
}

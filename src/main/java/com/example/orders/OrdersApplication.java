package com.example.orders;

import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.EnableScheduling;


@SpringBootApplication
@EnableScheduling
public class OrdersApplication {
	
	public static void main(String[] args) {
		SpringApplication.run(OrdersApplication.class, args);
	}

	@Bean
	MongoTransactionManager transactionManager(final MongoDatabaseFactory factory) {
		return new MongoTransactionManager(factory);
	}

	@Bean
	ApplicationRunner indexes(final MongoTemplate db) {
		return args -> {
			for (String c : new String[] { "orders", "counters", "outbox", "processed" })
				if (!db.collectionExists(c))
					db.createCollection(c);
			db.indexOps("orders").ensureIndex(new Index().on("uuid", Sort.Direction.ASC).unique());
			db.indexOps("orders")
					.ensureIndex(new Index().on("clientId", Sort.Direction.ASC).on("status", Sort.Direction.ASC));
			db.indexOps("outbox")
					.ensureIndex(new Index().on("published", Sort.Direction.ASC).on("createdAt", Sort.Direction.ASC));
		};
	}
}

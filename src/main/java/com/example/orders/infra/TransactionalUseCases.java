package com.example.orders.infra;

import com.example.orders.application.*;
import com.example.orders.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class TransactionalUseCases implements Ports.UseCases {
	
	private final OrderService delegate;

	public TransactionalUseCases(MongoAdapter adapter) {
		delegate = new OrderService(adapter, adapter);
	}

	public Order create(Ports.Create c) {
		return delegate.create(c);
	}

	public Order get(long id) {
		return delegate.get(id);
	}

	public List<Order> search(String clientId, Status status) {
		return delegate.search(clientId, status);
	}

	public Order change(long id, Status status, long version) {
		return delegate.change(id, status, version);
	}
}

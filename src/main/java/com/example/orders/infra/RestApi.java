package com.example.orders.infra;

import com.example.orders.application.*;
import com.example.orders.domain.*;
import org.springframework.web.bind.annotation.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.*;
import java.util.*;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/orders")
public class RestApi {
	
	private static final Logger log = LogManager.getLogger(RestApi.class);
	
	private final Ports.UseCases service;

	public RestApi(Ports.UseCases service) {
		this.service = service;
	}

	public record View(long id, String sku, int quantity, BigDecimal price, String uuid, String clientId, Status status,
			String deliveryStore, long version, BigDecimal total) {
		static View of(Order o) {
			return new View(o.id(), o.sku(), o.quantity(), o.price(), o.uuid(), o.clientId(), o.status(),
					o.deliveryStore(), o.version(), o.total());
		}
	}

	public record Change(Status status, Long version) {
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public View create(@RequestBody Ports.Create c) {
		log.info(":::: API Create operation {}", c);
		return View.of(service.create(c));
	}

	@GetMapping("/{id}")
	public View get(@PathVariable long id) {
		log.info(":::: API Get operation {}", id);
		return View.of(service.get(id));
	}

	@GetMapping
	public List<View> search(@RequestParam(required = false) String clientId,
			@RequestParam(required = false) Status status) {
		log.info(":::: API Search operation {}", status);
		return service.search(clientId, status).stream().map(View::of).toList();
	}

	@PatchMapping("/{id}/status")
	public View update(@PathVariable long id, @RequestBody Change c) {
		log.info(":::: API Update operation {}", c);
		if (c.status() == null || c.version() == null || c.version() < 0)
			throw new DomainError("status and nonnegative version required");
		return View.of(service.change(id, c.status(), c.version()));
	}
	
}

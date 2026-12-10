package com.example.orders.domain;

import java.util.Set;

public enum Status {
	
	Created, Paid, Forthcoming, Ready_Pickup, Delivered, Canceled;

	public Set<Status> next() {
		return switch (this) {
		case Created -> Set.of(Paid, Canceled);
		case Paid -> Set.of(Forthcoming, Canceled);
		case Forthcoming -> Set.of(Ready_Pickup);
		case Ready_Pickup -> Set.of(Delivered);
		default -> Set.of();
		};
	}
}

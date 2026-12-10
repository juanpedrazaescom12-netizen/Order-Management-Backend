package com.example.orders.infra;

import com.example.orders.application.Ports;
import com.example.orders.domain.DomainError;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.dao.*;
import com.mongodb.MongoException;
import java.util.Map;

@RestControllerAdvice
public class Errors {
	
	private ResponseEntity<Map<String, String>> error(int code, String message) {
		return ResponseEntity.status(code).body(Map.of("message", message));
	}

	@ExceptionHandler(Ports.Missing.class)
	public ResponseEntity<?> missing(Exception e) {
		return error(404, e.getMessage());
	}

	@ExceptionHandler({ Ports.Conflict.class, DuplicateKeyException.class, OptimisticLockingFailureException.class })
	public ResponseEntity<?> conflict(Exception e) {
		return error(409, "Concurrent modification or duplicate UUID; refresh and retry");
	}

	@ExceptionHandler(DomainError.class)
	public ResponseEntity<?> invalid(Exception e) {
		return error(422, e.getMessage());
	}

	@ExceptionHandler({ org.springframework.http.converter.HttpMessageNotReadableException.class,
			org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class })
	public ResponseEntity<?> bad(Exception e) {
		return error(400, "Malformed request");
	}

	@ExceptionHandler({ DataAccessException.class, org.springframework.transaction.TransactionException.class,
			MongoException.class })
	public ResponseEntity<?> database(Exception e) {
		for (Throwable t = e; t != null; t = t.getCause())
			if (t instanceof MongoException m && (m.getCode() == 112 || m.hasErrorLabel("TransientTransactionError")))
				return error(409, "Concurrent transaction; refresh and retry");
		return error(503, "Database operation unavailable");
	}
}

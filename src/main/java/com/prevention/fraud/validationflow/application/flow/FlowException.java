package com.prevention.fraud.validationflow.application.flow;

import java.util.List;

import com.prevention.fraud.validationflow.domain.flow.GraphValidator.GraphError;

/** Falhas de negócio das operações de flow; o adapter REST as converte em HTTP. */
public class FlowException extends RuntimeException {

	public enum Kind { NOT_FOUND, CONFLICT, INVALID, INVALID_CONFIGURATION, INVALID_INPUT, EXECUTION_NOT_FOUND }

	private final Kind kind;

	private final List<GraphError> errors;

	private FlowException(Kind kind, String message, List<GraphError> errors) {
		super(message);
		this.kind = kind;
		this.errors = errors;
	}

	public static FlowException notFound() {
		return new FlowException(Kind.NOT_FOUND, "flow not found", List.of());
	}

	public static FlowException callNotFound() {
		return new FlowException(Kind.NOT_FOUND, "provider call not found", List.of());
	}

	public static FlowException executionNotFound() {
		return new FlowException(Kind.EXECUTION_NOT_FOUND, "execution not found", List.of());
	}

	public static FlowException conflict(String message) {
		return new FlowException(Kind.CONFLICT, message, List.of());
	}

	public static FlowException conflict(String message, List<GraphError> errors) {
		return new FlowException(Kind.CONFLICT, message, errors);
	}

	public static FlowException invalidConfiguration(String message) {
		return new FlowException(Kind.INVALID_CONFIGURATION, message, List.of());
	}

	public static FlowException invalidInput(String message) {
		return new FlowException(Kind.INVALID_INPUT, message, List.of());
	}

	public static FlowException invalid(List<GraphError> errors) {
		return new FlowException(Kind.INVALID, "flow graph is invalid", errors);
	}

	public Kind kind() {
		return kind;
	}

	public List<GraphError> errors() {
		return errors;
	}

}

package com.prevention.fraud.validationflow.domain.flow;

/** Um campo do contrato de entrada de um flow. */
public record InputField(String name, String type, boolean required) {
}

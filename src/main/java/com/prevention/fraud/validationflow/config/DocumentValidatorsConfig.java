package com.prevention.fraud.validationflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.prevention.fraud.validationflow.application.validator.DocumentChecksumValidator;
import com.prevention.fraud.validationflow.application.validator.ValidatorStrategy;

/** Validators offline: sem credenciais, sem rede, sempre disponíveis. */
@Configuration
class DocumentValidatorsConfig {

	@Bean
	ValidatorStrategy cpfChecksumValidator() {
		return DocumentChecksumValidator.cpf();
	}

	@Bean
	ValidatorStrategy cnpjChecksumValidator() {
		return DocumentChecksumValidator.cnpj();
	}

}

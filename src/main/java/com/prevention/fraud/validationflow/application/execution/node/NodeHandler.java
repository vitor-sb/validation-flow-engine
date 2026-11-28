package com.prevention.fraud.validationflow.application.execution.node;

import com.prevention.fraud.validationflow.domain.execution.FlowExecution;

/** Executa um tipo de nó. O loop de execução resolve o handler por {@link #type()}; para criar um tipo novo, basta adicionar um handler. */
public interface NodeHandler {

	public String type();

	/** Devolve a execução terminal ou WAITING (END, falha, {@link NodeStep#pause}), ou nulo para seguir pelas transições do nó. */
	public FlowExecution handle(NodeStep step);

}

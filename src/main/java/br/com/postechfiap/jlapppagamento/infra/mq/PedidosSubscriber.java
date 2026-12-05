package br.com.postechfiap.jlapppagamento.infra.mq;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.core.JsonProcessingException;
import br.com.postechfiap.jlapppagamento.shared.logger.log.Logger;
import br.com.postechfiap.jlapppagamento.usecase.pagamento.PagamentoUseCase;

@Component
public class PedidosSubscriber {

  private final PagamentoUseCase pagamentoUseCase;

  private final Logger log;

  public PedidosSubscriber(PagamentoUseCase pagamentoUseCase, Logger log) {
    this.pagamentoUseCase = pagamentoUseCase;
    this.log = log;
  }

  // Sem catch: falha volta para o container, que faz retry e depois manda para pedidos-mq.dlq.
  @RabbitListener(queues = "${mq.queues.pedidos}")
  public void receive(String message) throws JsonProcessingException {
    log.info("Recebendo evento de pedido: {}", message);
    pagamentoUseCase.processarPedido(message);
  }
}

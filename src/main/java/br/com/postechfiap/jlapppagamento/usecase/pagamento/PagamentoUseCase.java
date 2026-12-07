package br.com.postechfiap.jlapppagamento.usecase.pagamento;

import org.springframework.stereotype.Service;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import br.com.postechfiap.jlapppagamento.domain.pagamento.dto.EventoPedidoDTO;
import br.com.postechfiap.jlapppagamento.domain.pagamento.gateway.IPagamentoGateway;
import br.com.postechfiap.jlapppagamento.shared.logger.log.Logger;

@Service
public class PagamentoUseCase {

  private final IPagamentoGateway pagamentoGateway;

  private final Logger log;

  public PagamentoUseCase(IPagamentoGateway pagamentoGateway, Logger log) {
    this.pagamentoGateway = pagamentoGateway;
    this.log = log;
  }

  // Idempotente por numeroPedido: mensagem repetida (redelivery, publish duplicado) é confirmada
  // sem efeito. Falha de parse ou de banco sobe para o listener (retry e depois DLQ).
  public void processarPedido(String message) throws JsonProcessingException {
    ObjectMapper mapper = new ObjectMapper();
    mapper.registerModule(new JavaTimeModule());
    mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    EventoPedidoDTO eventoPedidoDTO = mapper.readValue(message, EventoPedidoDTO.class);
    // sem numeroPedido não há como deduplicar: vai para a DLQ
    if (eventoPedidoDTO.getNumeroPedido() == null || eventoPedidoDTO.getNumeroPedido().isBlank()) {
      throw new IllegalArgumentException("Evento de pedido sem numeroPedido");
    }

    if (pagamentoGateway.existePedido(eventoPedidoDTO.getNumeroPedido())) {
      log.info("Pedido {} já recebido antes: mensagem repetida ignorada.",
          eventoPedidoDTO.getNumeroPedido());
      return;
    }

    EventoPedidoDTO dto = pagamentoGateway.inserir(eventoPedidoDTO);
    log.info("Pedido de pagamento recebido e processado com sucesso: {}", dto);
  }

}

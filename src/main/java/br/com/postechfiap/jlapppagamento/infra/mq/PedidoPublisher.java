package br.com.postechfiap.jlapppagamento.infra.mq;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import br.com.postechfiap.jlapppagamento.domain.pagamento.dto.EventoPedidoDTO;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PedidoPublisher {

  static final long TIMEOUT_CONFIRM_MS = 5000;

  private final RabbitTemplate rabbitTemplate;
  private final Queue statusPedidoQueue;

  // Publisher confirm (spring.rabbitmq.publisher-confirm-type=simple): nack ou timeout vira
  // exceção para quem chamou, em vez de sucesso silencioso.
  public void send(EventoPedidoDTO eventoPedidoDTO) throws JsonProcessingException {
    String json = convertIntoJson(eventoPedidoDTO);
    rabbitTemplate.invoke(ops -> {
      ops.convertAndSend(statusPedidoQueue.getName(), json);
      ops.waitForConfirmsOrDie(TIMEOUT_CONFIRM_MS);
      return null;
    });
  }

  public String convertIntoJson(EventoPedidoDTO eventoPedidoDTO) throws JsonProcessingException {
    ObjectMapper mapper = new ObjectMapper();
    mapper.registerModule(new JavaTimeModule());
    return mapper.writeValueAsString(eventoPedidoDTO);
  }

}

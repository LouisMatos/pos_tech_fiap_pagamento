package br.com.postechfiap.jlapppagamento.infra.mq;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.fasterxml.jackson.core.JsonProcessingException;
import br.com.postechfiap.jlapppagamento.shared.logger.log.Logger;
import br.com.postechfiap.jlapppagamento.usecase.pagamento.PagamentoUseCase;

@ExtendWith(MockitoExtension.class)
class PedidosSubscriberTest {

  @Mock
  private PagamentoUseCase pagamentoUseCase;

  @Mock
  private Logger log;

  @InjectMocks
  private PedidosSubscriber pedidosSubscriber;

  @Test
  void receiveDelegaParaOUseCase() throws JsonProcessingException {
    pedidosSubscriber.receive("msg");

    verify(pagamentoUseCase).processarPedido("msg");
  }

  @Test
  void receiveNaoEngoleFalha() throws JsonProcessingException {
    doThrow(new IllegalStateException("banco fora")).when(pagamentoUseCase).processarPedido("msg");

    assertThrows(IllegalStateException.class, () -> pedidosSubscriber.receive("msg"));
  }
}

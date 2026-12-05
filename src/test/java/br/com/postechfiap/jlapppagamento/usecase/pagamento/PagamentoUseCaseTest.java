package br.com.postechfiap.jlapppagamento.usecase.pagamento;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.fasterxml.jackson.core.JsonProcessingException;
import br.com.postechfiap.jlapppagamento.domain.pagamento.dto.EventoPedidoDTO;
import br.com.postechfiap.jlapppagamento.domain.pagamento.gateway.IPagamentoGateway;
import br.com.postechfiap.jlapppagamento.shared.logger.log.Logger;

@ExtendWith(MockitoExtension.class)
class PagamentoUseCaseTest {

  private static final String EVENTO = "{\"id\": 11, \"numeroPedido\": \"IXUHGD\","
      + " \"statusPagamento\": \"AGUARDANDO\", \"estado\": \"RECEBIDO\","
      + " \"dataPedido\": [2024, 5, 18, 21, 50, 28, 69400700], \"valorPedido\": 169.17}";

  @Mock
  private IPagamentoGateway pagamentoGateway;

  @Mock
  private Logger log;

  @InjectMocks
  private PagamentoUseCase pagamentoUseCase;

  @Test
  void processarPedidoInsereQuandoPedidoNovo() throws JsonProcessingException {
    when(pagamentoGateway.existePedido("IXUHGD")).thenReturn(false);

    pagamentoUseCase.processarPedido(EVENTO);

    ArgumentCaptor<EventoPedidoDTO> dto = ArgumentCaptor.forClass(EventoPedidoDTO.class);
    verify(pagamentoGateway).inserir(dto.capture());
    org.junit.jupiter.api.Assertions.assertEquals("IXUHGD", dto.getValue().getNumeroPedido());
  }

  @Test
  void processarPedidoIgnoraMensagemRepetida() throws JsonProcessingException {
    when(pagamentoGateway.existePedido("IXUHGD")).thenReturn(true);

    pagamentoUseCase.processarPedido(EVENTO);

    verify(pagamentoGateway, never()).inserir(any());
  }

  @Test
  void processarPedidoAceitaCampoDesconhecido() throws JsonProcessingException {
    String comCampoNovo = EVENTO.replace("{\"id\": 11,", "{\"id\": 11, \"campoNovo\": \"x\",");

    pagamentoUseCase.processarPedido(comCampoNovo);

    verify(pagamentoGateway).inserir(any());
  }

  @Test
  void processarPedidoPropagaJsonInvalidoParaIrParaDlq() {
    assertThrows(JsonProcessingException.class,
        () -> pagamentoUseCase.processarPedido("invalidJsonMessage"));
    verify(pagamentoGateway, never()).inserir(any());
  }
}

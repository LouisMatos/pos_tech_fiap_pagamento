package br.com.postechfiap.jlapppagamento.infra.webhook.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import br.com.postechfiap.jlapppagamento.domain.webhook.dto.WebhookDTO;
import br.com.postechfiap.jlapppagamento.shared.logger.log.Logger;
import br.com.postechfiap.jlapppagamento.usecase.webhook.AssinaturaWebhook;
import br.com.postechfiap.jlapppagamento.usecase.webhook.WebhookUseCase;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

class WebhookControllerTest {

  private static final byte[] CORPO = ("{\"id_notificacao\":\"10000P0001\","
      + "\"tipo_evento\":\"notificacao_atualizacao_status_pagamento\","
      + "\"data_evento\":\"14/01/2024 13:23:41\",\"id_webhook\":\"10000W0001\","
      + "\"data\":{\"numero_pedido\":\"IXUHGD\",\"pagamento\":\"APROVADO\"}}")
      .getBytes(StandardCharsets.UTF_8);

  @Mock
  private WebhookUseCase webhookUseCase;

  @Mock
  private Logger log;

  private final AssinaturaWebhook assinatura = new AssinaturaWebhook("segredo-de-teste");

  private ValidatorFactory validatorFactory;

  private WebhookController controller;

  private AutoCloseable mocks;

  @BeforeEach
  void setUp() {
    mocks = MockitoAnnotations.openMocks(this);
    validatorFactory = Validation.buildDefaultValidatorFactory();
    controller = new WebhookController(webhookUseCase, assinatura, new ObjectMapper(),
        validatorFactory.getValidator(), log);
  }

  @AfterEach
  void tearDown() throws Exception {
    validatorFactory.close();
    mocks.close();
  }

  @Test
  void inserirReturnsAcceptedWhenAssinaturaValida() {
    ResponseEntity<Void> response = controller.inserir(assinatura.assinar(CORPO), CORPO);

    assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
    ArgumentCaptor<WebhookDTO> dto = ArgumentCaptor.forClass(WebhookDTO.class);
    verify(webhookUseCase).recuperandoEventoWebhook(dto.capture());
    assertEquals("notificacao_atualizacao_status_pagamento", dto.getValue().getTipoEvento());
  }

  @Test
  void inserirReturnsUnauthorizedWhenAssinaturaAusente() {
    ResponseEntity<Void> response = controller.inserir(null, CORPO);

    assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    verify(webhookUseCase, never()).recuperandoEventoWebhook(any());
  }

  @Test
  void inserirReturnsUnauthorizedWhenAssinaturaDeOutroSegredo() {
    String deOutroSegredo = new AssinaturaWebhook("outro-segredo").assinar(CORPO);

    ResponseEntity<Void> response = controller.inserir(deOutroSegredo, CORPO);

    assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    verify(webhookUseCase, never()).recuperandoEventoWebhook(any());
  }

  @Test
  void inserirReturnsBadRequestWhenJsonInvalidoMesmoAssinado() {
    byte[] lixo = "nao-e-json".getBytes(StandardCharsets.UTF_8);

    ResponseEntity<Void> response = controller.inserir(assinatura.assinar(lixo), lixo);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    verify(webhookUseCase, never()).recuperandoEventoWebhook(any());
  }

  @Test
  void inserirReturnsBadRequestWhenTipoEventoAusente() {
    byte[] semTipo = "{\"id_notificacao\":\"1\"}".getBytes(StandardCharsets.UTF_8);

    ResponseEntity<Void> response = controller.inserir(assinatura.assinar(semTipo), semTipo);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    verify(webhookUseCase, never()).recuperandoEventoWebhook(any());
  }
}

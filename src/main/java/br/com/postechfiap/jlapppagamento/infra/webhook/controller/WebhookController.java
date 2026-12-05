package br.com.postechfiap.jlapppagamento.infra.webhook.controller;

import java.io.IOException;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.fasterxml.jackson.databind.ObjectMapper;
import br.com.postechfiap.jlapppagamento.domain.webhook.dto.WebhookDTO;
import br.com.postechfiap.jlapppagamento.shared.logger.log.Logger;
import br.com.postechfiap.jlapppagamento.usecase.webhook.AssinaturaWebhook;
import br.com.postechfiap.jlapppagamento.usecase.webhook.WebhookUseCase;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

@RestController
@RequestMapping(path = "/api/v1/webhook")
public class WebhookController {

  static final String HEADER_ASSINATURA = "X-Webhook-Signature";

  private final WebhookUseCase webhookUseCase;

  private final AssinaturaWebhook assinaturaWebhook;

  private final ObjectMapper objectMapper;

  private final Validator validator;

  private final Logger log;

  public WebhookController(WebhookUseCase webhookUseCase, AssinaturaWebhook assinaturaWebhook,
      ObjectMapper objectMapper, Validator validator, Logger log) {
    this.webhookUseCase = webhookUseCase;
    this.assinaturaWebhook = assinaturaWebhook;
    this.objectMapper = objectMapper;
    this.validator = validator;
    this.log = log;
  }

  // Corpo bruto: a assinatura é sobre os bytes recebidos, antes de qualquer desserialização.
  @PostMapping
  public ResponseEntity<Void> inserir(
      @RequestHeader(value = HEADER_ASSINATURA, required = false) String assinatura,
      @RequestBody byte[] corpo) {
    if (!assinaturaWebhook.valida(corpo, assinatura)) {
      log.info("Webhook rejeitado: assinatura ausente ou inválida.");
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    WebhookDTO webhookDTO;
    try {
      webhookDTO = objectMapper.readValue(corpo, WebhookDTO.class);
    } catch (IOException e) {
      return ResponseEntity.badRequest().build();
    }
    Set<ConstraintViolation<WebhookDTO>> violacoes = validator.validate(webhookDTO);
    if (!violacoes.isEmpty()) {
      return ResponseEntity.badRequest().build();
    }

    log.info("Iniciando a coleta do webhook.");
    webhookUseCase.recuperandoEventoWebhook(webhookDTO);
    return ResponseEntity.accepted().build();
  }

}

package br.com.postechfiap.jlapppagamento.usecase.webhook;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Aceita o webhook só se X-Webhook-Signature = hex(HMAC-SHA256(segredo, corpo bruto)).
 * Sem segredo configurado o boot falha (placeholder sem default): não existe modo "aceita tudo".
 */
@Component
public class AssinaturaWebhook {

  private static final String ALGORITMO = "HmacSHA256";

  private final SecretKeySpec chave;

  public AssinaturaWebhook(@Value("${webhook.secret}") String segredo) {
    if (segredo == null || segredo.isBlank()) {
      throw new IllegalStateException("webhook.secret não configurado");
    }
    this.chave = new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), ALGORITMO);
  }

  public boolean valida(byte[] corpo, String assinaturaHex) {
    if (corpo == null || assinaturaHex == null || assinaturaHex.isBlank()) {
      return false;
    }
    byte[] esperada = assinar(corpo).getBytes(StandardCharsets.UTF_8);
    byte[] recebida = assinaturaHex.trim().toLowerCase().getBytes(StandardCharsets.UTF_8);
    return MessageDigest.isEqual(esperada, recebida);
  }

  public String assinar(byte[] corpo) {
    try {
      Mac mac = Mac.getInstance(ALGORITMO);
      mac.init(chave);
      return HexFormat.of().formatHex(mac.doFinal(corpo));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("HmacSHA256 indisponível", e);
    }
  }
}

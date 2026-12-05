package br.com.postechfiap.jlapppagamento.usecase.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class AssinaturaWebhookTest {

  private final AssinaturaWebhook assinatura = new AssinaturaWebhook("key");

  private final byte[] corpo =
      "The quick brown fox jumps over the lazy dog".getBytes(StandardCharsets.UTF_8);

  @Test
  void assinarProduzHmacSha256HexConhecido() {
    // Vetor publico de HMAC-SHA256 (key="key", mensagem acima)
    assertEquals("f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8",
        assinatura.assinar(corpo));
  }

  @Test
  void validaAceitaAssinaturaCorretaEmQualquerCaixa() {
    String hex = assinatura.assinar(corpo);
    assertTrue(assinatura.valida(corpo, hex));
    assertTrue(assinatura.valida(corpo, hex.toUpperCase()));
  }

  @Test
  void validaRejeitaAssinaturaAusenteOuCorpoAlterado() {
    String hex = assinatura.assinar(corpo);
    assertFalse(assinatura.valida(corpo, null));
    assertFalse(assinatura.valida(corpo, " "));
    assertFalse(assinatura.valida(null, hex));
    assertFalse(assinatura.valida("outro corpo".getBytes(StandardCharsets.UTF_8), hex));
  }

  @Test
  void construtorFalhaSemSegredo() {
    assertThrows(IllegalStateException.class, () -> new AssinaturaWebhook(" "));
    assertThrows(IllegalStateException.class, () -> new AssinaturaWebhook(null));
  }
}

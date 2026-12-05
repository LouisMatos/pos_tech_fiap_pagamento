package br.com.postechfiap.jlapppagamento.infra.config;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

/**
 * hom/prod nao tem application-{env}.yml: tudo que o MQConfig injeta precisa estar no base.
 */
class ApplicationYmlBaseTest {

  @Test
  void baseYmlDefineChavesDoMqUsadasPeloMqConfig() {
    YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
    yaml.setResources(new ClassPathResource("application.yml"));
    Properties props = yaml.getObject();

    assertNotNull(props);
    for (String key : new String[] {"mq.queues.pedidos", "mq.queues.statuspedidos",
        "mq.exchanges.direct", "mq.routing.key.pedidos", "mq.routing.key.statuspedidos",
        "spring.data.mongodb.uri"}) {
      assertNotNull(props.getProperty(key), "faltando no application.yml: " + key);
    }
  }
}

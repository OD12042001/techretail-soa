package com.techretail.techretail_notificacion;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.amqp.autoconfigure.RabbitProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class TechretailNotificacionApplicationTests {

	@Autowired
	private Environment environment;

	@Autowired
	private RabbitProperties rabbitProperties;

	@Test
	void contextLoads() {
	}

	@Test
	void elAutoStartupDeListenersEstaApagadoEnPruebas() {
		assertThat(environment.getProperty("spring.rabbitmq.listener.simple.auto-startup")).isEqualTo("false");
		assertThat(rabbitProperties.getListener().getSimple().isAutoStartup()).isFalse();
	}

	@Test
	void losListenersRechazanSinReencolarConReintentosAcotadosHaciaDlq() {
		var simple = rabbitProperties.getListener().getSimple();
		assertThat(simple.getDefaultRequeueRejected()).isFalse();
		assertThat(simple.getRetry().isEnabled()).isTrue();
		assertThat(simple.getRetry().getMaxRetries()).isEqualTo(2L);
	}

	/**
	 * Prueba de regresion del bug de configuracion: mientras los archivos
	 * application.properties contenian YAML, Spring los ignoraba y estas
	 * propiedades no existian en el Environment.
	 */
	@Test
	void laConfiguracionDelModuloSeAplica() {
		assertThat(environment.getProperty("server.port")).isEqualTo("8086");
		assertThat(environment.getProperty("spring.application.name")).isEqualTo("techretail-notificacion");
		assertThat(environment.getProperty("spring.flyway.locations")).isEqualTo("classpath:db/migration");
	}

}
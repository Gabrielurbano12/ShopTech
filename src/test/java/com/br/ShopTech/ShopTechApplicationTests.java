package com.br.ShopTech;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

// Sobe a aplicação INTEIRA (todos os beans, segurança, JPA) para garantir que ela inicia.
// O profile "test" (src/test/resources/application-test.properties) troca o MySQL pelo H2
// em memória, então o teste roda em qualquer máquina, sem banco instalado nem variáveis.
@SpringBootTest
@ActiveProfiles("test")
class ShopTechApplicationTests {

	@Test
	void contextLoads() {
	}

}

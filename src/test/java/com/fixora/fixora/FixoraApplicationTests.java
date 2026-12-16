package com.fixora.fixora;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "FIXORA_RUN_DB_TESTS", matches = "true")
class FixoraApplicationTests {

	@Test
	void contextLoadsWithMysqlAndFlyway() {
	}

}

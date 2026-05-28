package com.mitac.rule_engine;

import com.mitac.rule_engine.domain.port.AppCusresPort;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Smoke-test: loads the full application context using @MockitoBean to replace
 * infrastructure beans that require live servers (DB / Kafka) in CI environments.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class RuleEngineApplicationTests {

	/** Mock out DB persistence so the context loads without a real DataSource. */
	@MockitoBean
	private AppCusresPort appCusresPort;

	@Test
	void contextLoads() {
	}

}

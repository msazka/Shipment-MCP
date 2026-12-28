package com.azka.shipment_mcp;

import java.util.List;

import io.modelcontextprotocol.server.transport.DefaultServerTransportSecurityValidator;
import org.springframework.ai.mcp.customizer.McpServerCustomizer;
import org.springframework.ai.mcp.server.webmvc.transport.WebMvcStreamableServerTransportProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Rejects requests whose Host or Origin is not local. Binding to 127.0.0.1 alone does not stop a web page from
 * reaching the server through the user's browser (DNS rebinding).
 */
@Configuration
class McpSecurityConfig {

	@Bean
	McpServerCustomizer<WebMvcStreamableServerTransportProvider.Builder> localOnlyTransport() {
		var validator = DefaultServerTransportSecurityValidator.builder()
			.allowedHosts(List.of("localhost:*", "127.0.0.1:*"))
			.allowedOrigins(List.of("http://localhost:*", "http://127.0.0.1:*", "https://localhost:*",
					"https://127.0.0.1:*"))
			.build();
		return transport -> transport.securityValidator(validator);
	}

}

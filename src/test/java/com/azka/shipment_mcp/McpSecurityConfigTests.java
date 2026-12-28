package com.azka.shipment_mcp;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class McpSecurityConfigTests {

	private static final String INITIALIZE = """
			{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18",
			"capabilities":{},"clientInfo":{"name":"test","version":"1"}}}
			""";

	@Autowired
	private MockMvc mvc;

	@ParameterizedTest
	@ValueSource(strings = { "localhost:8080", "127.0.0.1:8080", "localhost" })
	void acceptsLocalHostWithoutOrigin(String host) throws Exception {
		mvc.perform(initialize(host)).andExpect(status().isOk());
	}

	@ParameterizedTest
	@ValueSource(strings = { "http://localhost:6274", "http://127.0.0.1:6274" })
	void acceptsLocalOrigin(String origin) throws Exception {
		mvc.perform(initialize("localhost:8080").header("Origin", origin)).andExpect(status().isOk());
	}

	@ParameterizedTest
	@ValueSource(strings = { "evil.example:8080", "localhost.evil.example:8080", "192.168.1.10:8080" })
	void rejectsOtherHosts(String host) throws Exception {
		mvc.perform(initialize(host)).andExpect(status().isMisdirectedRequest());
	}

	@ParameterizedTest
	@ValueSource(strings = { "http://evil.example:8080", "http://localhost.evil.example", "null" })
	void rejectsOtherOrigins(String origin) throws Exception {
		mvc.perform(initialize("localhost:8080").header("Origin", origin)).andExpect(status().isForbidden());
	}

	@Test
	void rejectsDnsRebinding() throws Exception {
		mvc.perform(initialize("evil.example:8080").header("Origin", "http://evil.example:8080"))
			.andExpect(status().is4xxClientError());
	}

	private static MockHttpServletRequestBuilder initialize(String host) {
		return post("/mcp").header("Host", host)
			.contentType(MediaType.APPLICATION_JSON)
			.accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
			.content(INITIALIZE);
	}

}

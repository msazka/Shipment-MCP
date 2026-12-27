package com.azka.shipment_mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.azka.shipment_mcp.ShipmentTools.Status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ShipmentToolsTests {

	@Autowired
	private ShipmentTools tools;

	@Test
	void startsEmpty() {
		assertThat(tools.listShipments(null)).isEmpty();
	}

	@Test
	void createdShipmentIsVisibleToAllTools() {
		var created = tools.createShipment("Karachi", "Hamburg", "DHL");

		assertThat(created.id()).startsWith("SHP-");
		assertThat(created.status()).isEqualTo(Status.CREATED);
		assertThat(tools.getShipment(created.id())).isEqualTo(created);
		assertThat(tools.listShipments(null)).containsExactly(created);
		assertThat(tools.getShipmentStatus(created.id()).carrier()).isEqualTo("DHL");
	}

	@Test
	void statusUpdateReplacesDetailAndFilters() {
		var id = tools.createShipment("Lahore", "Berlin", null).id();

		tools.updateStatus(id, Status.LABEL_FAILED, "Address incomplete");
		assertThat(tools.getShipmentStatus(id).status()).isEqualTo("LABEL_FAILED");
		assertThat(tools.getShipmentStatus(id).detail()).isEqualTo("Address incomplete");
		assertThat(tools.listShipments(Status.LABEL_FAILED)).hasSize(1);
		assertThat(tools.listShipments(Status.DELIVERED)).isEmpty();

		assertThat(tools.updateStatus(id, Status.IN_TRANSIT, null).detail()).isNull();
	}

	@Test
	void unknownShipment() {
		assertThat(tools.getShipmentStatus("NOPE").status()).isEqualTo("NOT_FOUND");
		assertThatThrownBy(() -> tools.getShipment("NOPE")).hasMessageContaining("NOPE");
		assertThatThrownBy(() -> tools.updateStatus("NOPE", Status.DELIVERED, null)).hasMessageContaining("NOPE");
	}

}

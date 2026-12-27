package com.azka.shipment_mcp;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class ShipmentTools {

	public enum Status { CREATED, LABEL_FAILED, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, CANCELLED }

	public record Shipment(String id, String carrier, String origin, String destination, Status status, String detail,
			Instant updatedAt) {
	}

	public record ShipmentStatus(String trackingNumber, String carrier, String status, String detail,
			Instant updatedAt) {
	}

	private final JdbcClient jdbc;

	public ShipmentTools(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@McpTool(name = "get_shipment_status",
			description = "Get the current status of one shipment by tracking number. Use when someone asks where a parcel is or why it is stuck.")
	public ShipmentStatus getShipmentStatus(
			@McpToolParam(description = "Tracking number, e.g. SHP-1001") String trackingNumber) {
		return find(trackingNumber)
			.map(s -> new ShipmentStatus(s.id(), s.carrier(), s.status().name(), s.detail(), s.updatedAt()))
			.orElseGet(() -> new ShipmentStatus(trackingNumber, "UNKNOWN", "NOT_FOUND",
					"No shipment found. Ask the user to check the number.", null));
	}

	@McpTool(name = "get_shipment", description = "Look up a shipment by its tracking ID.")
	public Shipment getShipment(@McpToolParam(description = "Tracking ID, e.g. SHP-1001") String id) {
		return find(id).orElseThrow(() -> new IllegalArgumentException("No shipment found with ID " + id));
	}

	@McpTool(name = "list_shipments", description = "List all shipments, optionally filtered by status.")
	public List<Shipment> listShipments(@McpToolParam(required = false,
			description = "Optional status filter: CREATED, LABEL_FAILED, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, CANCELLED") Status status) {
		String where = status == null ? "" : " where status = :status";
		var query = jdbc.sql("select * from shipments" + where + " order by length(id), id");
		if (status != null) {
			query = query.param("status", status.name());
		}
		return query.query(ShipmentTools::mapRow).list();
	}

	@McpTool(name = "create_shipment", description = "Create a new shipment and return it with its tracking ID.")
	public Shipment createShipment(@McpToolParam(description = "Origin city") String origin,
			@McpToolParam(description = "Destination city") String destination,
			@McpToolParam(required = false, description = "Carrier, e.g. DHL or DPD") String carrier) {
		String id = "SHP-" + jdbc.sql("select nextval('shipment_seq')").query(Long.class).single();
		jdbc.sql("""
				insert into shipments (id, carrier, origin, destination, status, updated_at)
				values (:id, :carrier, :origin, :destination, :status, :updatedAt)
				""")
			.param("id", id)
			.param("carrier", carrier)
			.param("origin", origin)
			.param("destination", destination)
			.param("status", Status.CREATED.name())
			.param("updatedAt", now())
			.update();
		return getShipment(id);
	}

	@McpTool(name = "update_shipment_status",
			description = "Change the status of an existing shipment. Replaces the previous detail text.")
	public Shipment updateStatus(@McpToolParam(description = "Tracking ID") String id,
			@McpToolParam(description = "New status") Status status,
			@McpToolParam(required = false,
					description = "Extra detail, e.g. current location or the carrier's error message") String detail) {
		jdbc.sql("update shipments set status = :status, detail = :detail, updated_at = :updatedAt where id = :id")
			.param("status", status.name())
			.param("detail", detail)
			.param("updatedAt", now())
			.param("id", id)
			.update();
		return getShipment(id);
	}

	private Optional<Shipment> find(String id) {
		return jdbc.sql("select * from shipments where id = :id")
			.param("id", id)
			.query(ShipmentTools::mapRow)
			.optional();
	}

	private static OffsetDateTime now() {
		return OffsetDateTime.now(ZoneOffset.UTC);
	}

	private static Shipment mapRow(ResultSet rs, int rowNum) throws SQLException {
		return new Shipment(rs.getString("id"), rs.getString("carrier"), rs.getString("origin"),
				rs.getString("destination"), Status.valueOf(rs.getString("status")), rs.getString("detail"),
				rs.getObject("updated_at", OffsetDateTime.class).toInstant());

			}

}

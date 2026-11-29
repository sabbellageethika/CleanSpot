package com.cleanspot.config;

import java.util.List;
import java.util.Map;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class FacilityTypeColumnMigration implements ApplicationRunner {
	private static final String COLUMN_METADATA_SQL = """
			SELECT TABLE_NAME, COLUMN_NAME, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH
			FROM information_schema.columns
			WHERE table_schema = DATABASE()
			  AND ((table_name = 'facilities' AND column_name = 'type')
			    OR (table_name = 'complaints' AND column_name = 'status'))
			""";

	private final JdbcTemplate jdbcTemplate;

	public FacilityTypeColumnMigration(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public void run(ApplicationArguments args) {
		String databaseProduct = jdbcTemplate.execute((ConnectionCallback<String>) connection ->
				connection.getMetaData().getDatabaseProductName());
		if (!"MySQL".equalsIgnoreCase(databaseProduct)) {
			return;
		}

		List<Map<String, Object>> columns = jdbcTemplate.queryForList(COLUMN_METADATA_SQL);
		for (Map<String, Object> column : columns) {
			String table = String.valueOf(column.get("TABLE_NAME"));
			String name = String.valueOf(column.get("COLUMN_NAME"));
			String dataType = String.valueOf(column.get("DATA_TYPE"));
			Object lengthValue = column.get("CHARACTER_MAXIMUM_LENGTH");
			long length = lengthValue instanceof Number number ? number.longValue() : 0;
			long requiredLength = "facilities".equalsIgnoreCase(table) ? 30 : 20;
			if (!"varchar".equalsIgnoreCase(dataType) || length < requiredLength) {
				String sql = "facilities".equalsIgnoreCase(table)
						? "ALTER TABLE facilities MODIFY COLUMN type VARCHAR(30) NOT NULL"
						: "ALTER TABLE complaints MODIFY COLUMN status VARCHAR(20) NOT NULL";
				jdbcTemplate.execute(sql);
			}
		}
		if (columns.size() < 2) {
			throw new IllegalStateException("A required facility or complaint status column was not found after schema initialization.");
		}
	}
}

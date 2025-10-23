# Spring Boot Batch Project with Dual PostgreSQL DataSources

This project demonstrates a Spring Boot Batch application configured with two PostgreSQL database connections.

## Project Structure

```
nexus-data-fetcch/
├── src/
│   ├── main/
│   │   ├── java/com/example/batchproject/
│   │   │   ├── BatchProjectApplication.java
│   │   │   ├── config/
│   │   │   │   ├── PrimaryDataSourceConfig.java
│   │   │   │   └── SecondaryDataSourceConfig.java
│   │   │   └── batch/
│   │   │       └── SampleBatchJobConfig.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
├── pom.xml
└── README.md
```

## Configuration

### Database Configuration

The project is configured with two PostgreSQL datasources:

1. **Primary DataSource** - Source database for reading data
2. **Secondary DataSource** - Target database for writing data

Update the credentials in `src/main/resources/application.properties`:

```properties
# Primary Database
spring.datasource.primary.jdbc-url=jdbc:postgresql://localhost:5432/source_db
spring.datasource.primary.username=your_username
spring.datasource.primary.password=your_password

# Secondary Database
spring.datasource.secondary.jdbc-url=jdbc:postgresql://localhost:5432/target_db
spring.datasource.secondary.username=your_username
spring.datasource.secondary.password=your_password
```

## Sample Batch Job

The included sample batch job (`SampleBatchJobConfig`) demonstrates:

- **ItemReader**: Reads data from the primary database (source_table)
- **ItemProcessor**: Transforms data (e.g., converts names to uppercase)
- **ItemWriter**: Writes data to the secondary database (target_table)

### Sample Tables

Create these tables in your databases:

**Source Database (source_db):**
```sql
CREATE TABLE source_table (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255),
    value VARCHAR(255)
);

-- Insert sample data
INSERT INTO source_table (name, value) VALUES
('record1', 'value1'),
('record2', 'value2'),
('record3', 'value3');
```

**Target Database (target_db):**
```sql
CREATE TABLE target_table (
    id BIGINT PRIMARY KEY,
    name VARCHAR(255),
    value VARCHAR(255)
);
```

## Building and Running

### Build the project:
```bash
mvn clean install
```

### Run the application:
```bash
mvn spring-boot:run
```

### Run a specific batch job:
```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.batch.job.names=sampleJob"
```

## Key Components

### PrimaryDataSourceConfig
- Configures the primary (source) database connection
- Marked with `@Primary` annotation
- Provides `primaryDataSource`, `primaryJdbcTemplate`, and `primaryTransactionManager` beans

### SecondaryDataSourceConfig
- Configures the secondary (target) database connection
- Provides `secondaryDataSource`, `secondaryJdbcTemplate`, and `secondaryTransactionManager` beans

### SampleBatchJobConfig
- Defines a complete batch job with Reader, Processor, and Writer
- Reads from primary database
- Writes to secondary database
- Processes data in chunks of 100 records

## Dependencies

- Spring Boot 2.7.18
- Spring Batch
- PostgreSQL Driver
- HikariCP (Connection Pool)
- Java 11

## Customization

To customize the batch job for your use case:

1. Modify the SQL queries in `itemReader()` and `itemWriter()` methods
2. Update the transformation logic in `itemProcessor()`
3. Adjust chunk size in the `sampleStep()` method
4. Create additional batch jobs by adding new configuration classes

## Notes

- Spring Batch metadata tables will be automatically created in the primary database
- Jobs are disabled on startup (`spring.batch.job.enabled=false`) - run them manually via JobLauncher or command line
- Connection pooling is configured with HikariCP for both datasources

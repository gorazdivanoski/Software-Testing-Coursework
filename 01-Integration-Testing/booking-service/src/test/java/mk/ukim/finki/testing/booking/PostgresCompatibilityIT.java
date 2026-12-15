package mk.ukim.finki.testing.booking;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Testcontainers
public class PostgresCompatibilityIT {

    @Container
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("booking_test")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name",
                () -> "org.postgresql.Driver");
    }

    @Autowired
    private DataSource dataSource;

    @Autowired
    private WorkshopRepository workshopRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private EntityManager entityManager;

    // Verifies JPA persistence, relationships, and unique constraints in a real PostgreSQL database.
    @Test
    void shouldPersistAndEnforceConstraintsInPostgres() throws SQLException {

        // Verify that the actual database is PostgreSQL
        try (Connection connection = dataSource.getConnection()) {
            assertEquals(
                    "PostgreSQL",
                    connection.getMetaData().getDatabaseProductName()
            );
        }

        // Arrange
        Workshop workshop = workshopRepository.saveAndFlush(
                new Workshop("PG-01", "PostgreSQL Workshop", true)
        );

        Registration registration = new Registration(
                "PG-REG-01",
                "Ana",
                "ana@example.com",
                "C-01",
                2,
                workshop
        );

        // Act: persist and reload from database
        Registration saved =
                registrationRepository.saveAndFlush(registration);

        entityManager.clear();

        Registration found = registrationRepository
                .findByReference("PG-REG-01")
                .orElseThrow();

        // Assert persistence and relationships
        assertNotNull(saved.getId());
        assertEquals("Ana", found.getAttendee());
        assertEquals("ana@example.com", found.getEmail());
        assertEquals(2, found.getTickets());
        assertEquals("PG-01", found.getWorkshop().getCode());

        // Verify PostgreSQL unique constraint
        Workshop persistedWorkshop = workshopRepository
                .findByCode("PG-01")
                .orElseThrow();

        Registration duplicate = new Registration(
                "PG-REG-02",
                "Marko",
                "ana@example.com",
                "C-02",
                1,
                persistedWorkshop
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> registrationRepository.saveAndFlush(duplicate)
        );
    }


}

package mk.ukim.finki.testing.booking;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class WorkshopRepositoryIT {

    @Autowired
    private WorkshopRepository workshopRepository;

    @Autowired
    private EntityManager entityManager;


    // Verifies saving and retrieving a workshop by code.
    @Test
    void shouldSaveAndFindWorkshopByCode() {

        //Arrange
        Workshop workshop = new Workshop(
                "IT-JAVA-01", "Java Testing", true
        );

        //Act
        Workshop saved = workshopRepository.saveAndFlush(workshop);

        entityManager.clear();

        Workshop found = workshopRepository.findByCode("IT-JAVA-01").orElseThrow();

        //Assert
        assertNotNull(saved.getId());
        assertEquals(saved.getId(), found.getId());
        assertEquals("IT-JAVA-01", found.getCode());
        assertEquals("Java Testing", found.getTitle());
        assertTrue(found.isOpen());
    }

    // Verifies that an unknown code returns an empty Optional.
    @Test
    void shouldReturnEmptyForUnknownCode() {

        //Act
        var result = workshopRepository.findByCode("UNKNOWN-999");

        //Assert
        assertTrue(result.isEmpty());
    }

    // Verifies that the database rejects duplicate workshop codes.
    @Test
    void shouldRejectDuplicateWorkshopCode() {

        //Arrange
        Workshop first = new Workshop(
                "IT-DUP-01", "First Workshop", true
        );

        Workshop second = new Workshop(
                "IT-DUP-01", "Second Workshop", false
        );

        workshopRepository.saveAndFlush(first);

        //Act and Assert
        assertThrows(
                DataIntegrityViolationException.class,
                () -> workshopRepository.saveAndFlush(second)
        );

    }
}

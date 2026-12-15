package mk.ukim.finki.testing.booking;


import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class RegistrationRepositoryIT {

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private WorkshopRepository workshopRepository;

    @Autowired
    private EntityManager entityManager;

    // Test fixtures
    private Workshop createWorkshop(String code) {
        return workshopRepository.saveAndFlush(
                new Workshop(code, "Testing Workshop", true)
        );
    }

    private Registration createRegistration(
            String reference, String attendee, String email, Workshop workshop) {

        return new Registration(reference, attendee, email, "C-01", 2, workshop);
    }

    // Verifies registration persistence, retrieval, and its workshop relationship.
    @Test
    void shouldSaveAndFlushRegistrationByReference() {
        //Arrange
        Workshop workshop = createWorkshop("IT-SAVE-01");

        Registration registration = createRegistration("IT-REG-01", "Ana", "ana@example.com", workshop);

        //Act
        Registration saved = registrationRepository.saveAndFlush(registration);

        entityManager.clear();

        Registration found = registrationRepository.findByReference("IT-REG-01").orElseThrow();

        //Assert
        assertNotNull(saved.getId());
        assertEquals(saved.getId(), found.getId());
        assertEquals("IT-REG-01", found.getReference());
        assertEquals("Ana", found.getAttendee());
        assertEquals("ana@example.com", found.getEmail());
        assertEquals("C-01", found.getMemberId());
        assertEquals(2, found.getTickets());
        assertEquals("IT-SAVE-01", found.getWorkshop().getCode());
    }

    // Verifies that an unknown reference returns an empty Optional
    @Test
    void shouldReturnEmptyForUnknownReference() {
        //Act
        var result = registrationRepository.findByReference("UNKNOWN-999");

        //Assert
        assertTrue(result.isEmpty());
    }

    // Verifies that the database rejects duplicate registration references.
    @Test
    void shouldRejectDuplicateReference() {

        //Arrange
        Workshop workshop = createWorkshop("IT-REF-01");

        registrationRepository.saveAndFlush(createRegistration(
                "DUP-REF-01", "Ana", "ana@example.com", workshop)
        );

        Registration duplicate = createRegistration(
                "DUP-REF-01", "Marko", "marko@example.com", workshop
        );

        //Act and Assert
        assertThrows(
                DataIntegrityViolationException.class,
                () -> registrationRepository.saveAndFlush(duplicate)
        );
    }

    // Verifies that duplicate emails are rejected within the same workshop.
    @Test
    void shouldRejectSameEmailInSameWorkshop() {
        //Arrange
        Workshop workshop = createWorkshop("IT-EMAIL-01");

        registrationRepository.saveAndFlush(
                createRegistration("EMAIL-REF-01", "Ana", "same@example.com", workshop
                )
        );

        Registration duplicate = createRegistration(
                "EMAIL-REF-02", "Marko", "same@example.com", workshop
        );

        //Act and Assert
        assertThrows(
                DataIntegrityViolationException.class,
                () -> registrationRepository.saveAndFlush(duplicate)
        );
    }

    // Verifies that the same email is allowed in different workshops.
    @Test
    void shouldAllowSameEmailInDifferentWorkshops() {
        //Arrange
        Workshop first = createWorkshop("IT-WORK-A");
        Workshop second = createWorkshop("IT-WORK-B");

        Registration reg1 = createRegistration(
                "DIFF-REF-01", "Ana", "shared@example.com", first
        );

        Registration reg2 = createRegistration(
                "DIFF-REF-02", "Ana", "shared@example.com", second
        );

        //Act
        registrationRepository.saveAndFlush(reg1);
        registrationRepository.saveAndFlush(reg2);

        entityManager.clear();

        //Assert
        Registration found1 = registrationRepository.findByReference("DIFF-REF-01").orElseThrow();

        Registration found2 = registrationRepository.findByReference("DIFF-REF-02").orElseThrow();

        assertEquals("IT-WORK-A", found1.getWorkshop().getCode());
        assertEquals("IT-WORK-B", found2.getWorkshop().getCode());
        assertEquals(found1.getEmail(), found2.getEmail());
    }

    // Verifies case-sensitive registration searching by attendee name prefix.
    @Test
    void shouldFindRegistrationsByAttendeePrefix() {

        // Arrange
        Workshop workshop = createWorkshop("IT-PREFIX-01");

        registrationRepository.saveAndFlush(
                createRegistration(
                        "PREFIX-01", "Ana", "ana@example.com", workshop
                )
        );

        registrationRepository.saveAndFlush(
                createRegistration(
                        "PREFIX-02", "Andrea", "andrea@example.com", workshop
                )
        );

        registrationRepository.saveAndFlush(
                createRegistration(
                        "PREFIX-03", "Marko", "marko@example.com", workshop
                )
        );

        registrationRepository.saveAndFlush(
                createRegistration(
                        "PREFIX-04", "ana", "lowercase@example.com", workshop
                )
        );

        entityManager.clear();

        //Act
        Page<Registration> result = registrationRepository.findByWorkshopCodeAndAttendeeStartingWith(
                "IT-PREFIX-01",
                "An",
                PageRequest.of(0, 10, Sort.by("attendee").ascending()
                )
        );

        //Assert
        assertEquals(2, result.getTotalElements());

        List<String> names = result.getContent().stream().map(Registration::getAttendee).toList();

        assertEquals(List.of("Ana", "Andrea"), names);

    }

    // Verifies correct pagination and sorting of registrations.
    @Test
    void shouldSupportPaginationAndSorting() {

        // Arrange
        Workshop workshop = createWorkshop("IT-PAGE-01");

        registrationRepository.saveAndFlush(
                createRegistration(
                        "PAGE-01", "Cvetan", "cvetan@example.com", workshop
                )
        );

        registrationRepository.saveAndFlush(
                createRegistration(
                        "PAGE-02", "Ana", "ana@example.com", workshop
                )
        );

        registrationRepository.saveAndFlush(
                createRegistration(
                        "PAGE-03", "Bojan", "bojan@example.com", workshop
                )
        );

        entityManager.clear();

        //Act
        Sort sort = Sort.by("attendee").ascending();

        Page<Registration> firstPage = registrationRepository.findByWorkshopCodeAndAttendeeStartingWith(
                "IT-PAGE-01", "", PageRequest.of(0, 2, sort)
        );

        Page<Registration> secondPage = registrationRepository.findByWorkshopCodeAndAttendeeStartingWith(
                "IT-PAGE-01", "", PageRequest.of(1, 2, sort)
        );

        //Assert
        assertEquals(3, firstPage.getTotalElements());
        assertEquals(2, firstPage.getTotalPages());
        assertEquals(2, firstPage.getNumberOfElements());
        assertEquals(1, secondPage.getNumberOfElements());

        assertEquals(
                List.of("Ana", "Bojan"),
                firstPage.getContent().stream()
                        .map(Registration::getAttendee)
                        .toList()
        );

        assertEquals(
                List.of("Cvetan"),
                secondPage.getContent().stream()
                        .map(Registration::getAttendee)
                        .toList()
        );
    }

    // Verifies that the database rejects registrations with a null attendee.
    @Test
    void shouldRejectNullAttendee() {

        //Arrange
        Workshop workshop = createWorkshop("IT-NULL-01");

        Registration invalid = createRegistration(
                "NULL-REF-01", null, "test@example.com", workshop
        );

        //Act and Assert
        assertThrows(DataIntegrityViolationException.class,
                () -> registrationRepository.saveAndFlush(invalid)
        );
    }

    // Verifies that the database rejects registrations without a workshop.
    @Test
    void shouldRejectNullWorkshop() {

        //Arrange
        Registration invalid = createRegistration(
                "NULL-WORK-01", "Ana", "ana@example.com", null
        );

        //Act and Assert
        assertThrows(
                DataIntegrityViolationException.class,
                () -> registrationRepository.saveAndFlush(invalid)
        );
    }
}

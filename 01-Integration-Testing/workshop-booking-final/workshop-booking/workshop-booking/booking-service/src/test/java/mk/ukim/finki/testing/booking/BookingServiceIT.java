package mk.ukim.finki.testing.booking;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
@TestPropertySource(properties =
        "spring.datasource.url=jdbc:h2:mem:booking_service_it;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
public class BookingServiceIT {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private WorkshopRepository workshopRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @MockitoBean
    private MembershipGateway membership;

    @BeforeEach
    void setUp() {
        cleanDatabase();
    }

    @AfterEach
    void tearDown() {
        cleanDatabase();
    }

    private void cleanDatabase() {
        registrationRepository.deleteAllInBatch();
        workshopRepository.deleteAllInBatch();
    }

    private Workshop createWorkshop(String code, boolean open) {
        return workshopRepository.saveAndFlush(
                new Workshop(code, "Integration Testing", open)
        );
    }

    private BookingRequest request(String reference, String code, String attendee, String email, String memberId, int tickets) {
        return new BookingRequest(
                reference, code, attendee, email, memberId, tickets
        );
    }

    // Verifies successful registration, whitespace stripping, and email normalization.
    @Test
    void shouldRegisterAndNormalizeData() {

        // Arrange
        createWorkshop("IT-SVC-01", true);
        when(membership.isEligible("C-01")).thenReturn(true);

        BookingRequest input = request(
                "SVC-REG-01", "IT-SVC-01",
                "  Ana  ", "Ana@Example.com", "C-01", 2
        );

        // Act
        RegistrationView result = bookingService.register(input);

        RegistrationView found =
                bookingService.find("SVC-REG-01");

        // Assert
        assertNotNull(result.id());
        assertEquals("SVC-REG-01", result.reference());
        assertEquals("IT-SVC-01", result.workshopCode());
        assertEquals("Ana", result.attendee());
        assertEquals("ana@example.com", result.email());
        assertEquals("C-01", result.memberId());
        assertEquals(2, result.tickets());

        assertEquals(result.id(), found.id());
        assertEquals("IT-SVC-01", found.workshopCode());

        assertTrue(registrationRepository.findByReference("SVC-REG-01").isPresent());

        verify(membership).isEligible("C-01");
    }

    // Verifies input validation before membership checks.
    @Test
    void shouldRejectInvalidRequestsBeforeMembershipCheck() {

        // Arrange
        createWorkshop("IT-SVC-02", true);

        BookingRequest[] invalid = {
                null,
                request("BAD REF", "IT-SVC-02",
                        "Ana", "ana@example.com", "C-01", 2),
                request("BAD-02", "INVALID CODE",
                        "Ana", "ana@example.com", "C-01", 2),
                request("BAD-03", "IT-SVC-02",
                        "   ", "ana@example.com", "C-01", 2),
                request("BAD-04", "IT-SVC-02",
                        "Ana", " ana@example.com", "C-01", 2),
                request("BAD-05", "IT-SVC-02",
                        "Ana", "ana@example.com", "BAD ID", 2),
                request("BAD-06", "IT-SVC-02",
                        "Ana", "ana@example.com", "C-01", 6)
        };

        // Act and Assert
        for (BookingRequest input : invalid) {
            assertThrows(
                    BookingFailure.class,
                    () -> bookingService.register(input)
            );
        }

        // proveruva dali membership voopsto bil povikan
        verifyNoInteractions(membership);
        assertTrue(registrationRepository.findAll().isEmpty());
    }

    // Verifies duplicate rejection without modifying the existing registration.
    @Test
    void shouldRejectDuplicatesWithoutChangingOriginal() {

        // Arrange
        createWorkshop("IT-SVC-04", true);
        when(membership.isEligible("C-01")).thenReturn(true);

        bookingService.register(request(
                "SVC-ORIGINAL", "IT-SVC-04",
                "Ana", "ana@example.com", "C-01", 2
        ));

        // Same reference, different email
        BookingRequest duplicateReference = request(
                "SVC-ORIGINAL", "IT-SVC-04",
                "Marko", "marko@example.com", "C-01", 1
        );

        // Different reference, same normalized email
        BookingRequest duplicateEmail = request(
                "SVC-SECOND", "IT-SVC-04",
                "Ana", "ANA@EXAMPLE.COM", "C-01", 3
        );

        // Act and Assert
        assertThrows(
                DataIntegrityViolationException.class,
                () -> bookingService.register(duplicateReference)
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> bookingService.register(duplicateEmail)
        );

        Registration original = registrationRepository
                .findByReference("SVC-ORIGINAL")
                .orElseThrow();

        assertEquals("Ana", original.getAttendee());
        assertEquals("ana@example.com", original.getEmail());
        assertEquals(2, original.getTickets());

        assertTrue(registrationRepository
                .findByReference("SVC-SECOND").isEmpty());
    }

    // Verifies complete batch rollback when a member is ineligible.
    @Test
    void shouldRollbackBatchWhenMemberIsIneligible() {

        // Arrange
        createWorkshop("BATCH-02", true);

        when(membership.isEligible("C-01")).thenReturn(true);
        when(membership.isEligible("C-02")).thenReturn(false);

        BookingRequest first = request(
                "ROLLBACK-01", "BATCH-02",
                "Ana", "ana@example.com", "C-01", 2
        );

        BookingRequest second = request(
                "ROLLBACK-02", "BATCH-02",
                "Marko", "marko@example.com", "C-02", 1
        );

        // Act and Assert
        assertThrows(
                BookingFailure.class,
                () -> bookingService.registerBatch(
                        List.of(first, second)
                )
        );

        // Both registrations must be rolled back
        assertTrue(registrationRepository
                .findByReference("ROLLBACK-01").isEmpty());

        assertTrue(registrationRepository
                .findByReference("ROLLBACK-02").isEmpty());

        assertEquals(0, registrationRepository.count());

        verify(membership).isEligible("C-01");
        verify(membership).isEligible("C-02");
    }

    // Verifies rollback on a database conflict while preserving previously committed data.
    @Test
    void shouldRollbackBatchOnDatabaseConflict() {

        // Arrange
        createWorkshop("BATCH-03", true);
        when(membership.isEligible("C-01")).thenReturn(true);

        // Previously committed registration
        // petar e registriran i zacuvan vo baza
        bookingService.register(request(
                "EXISTING-01", "BATCH-03",
                "Petar", "petar@example.com", "C-01", 1
        ));

        BookingRequest first = request(
                "DB-ROLLBACK-01", "BATCH-03",
                "Ana", "ana@example.com", "C-01", 2
        );

        // Same email, different case: unique constraint violation
        BookingRequest second = request(
                "DB-ROLLBACK-02", "BATCH-03",
                "Marko", "ANA@EXAMPLE.COM", "C-01", 3
        );

        // grupna registracija
        // Act and Assert
        assertThrows(
                DataIntegrityViolationException.class,
                () -> bookingService.registerBatch(
                        List.of(first, second)
                )
        );

        // Both batch registrations must be rolled back
        assertTrue(registrationRepository
                .findByReference("DB-ROLLBACK-01").isEmpty());

        assertTrue(registrationRepository
                .findByReference("DB-ROLLBACK-02").isEmpty());

        // Previously committed registration remains unchanged
        Registration existing = registrationRepository
                .findByReference("EXISTING-01")
                .orElseThrow();

        assertEquals("Petar", existing.getAttendee());
        assertEquals("petar@example.com", existing.getEmail());
        assertEquals(1, existing.getTickets());

        assertEquals(1, registrationRepository.count());
    }

    // Verifies batch rollback when a later registration contains invalid input.
    @Test
    void shouldRollbackBatchWhenLaterRequestIsInvalid() {

        // First registration is flushed, but the second one is invalid.
        createWorkshop("BATCH-VALIDATION", true);
        when(membership.isEligible("C-01")).thenReturn(true);

        BookingRequest first = request(
                "BATCH-VALID-01", "BATCH-VALIDATION",
                "Ana", "ana@example.com", "C-01", 2
        );

        BookingRequest invalid = request(
                "BAD REF", "BATCH-VALIDATION",
                "Marko", "marko@example.com", "C-02", 1
        );

        BookingFailure error = assertThrows(
                BookingFailure.class,
                () -> bookingService.registerBatch(List.of(first, invalid))
        );

        assertEquals("INVALID_INPUT", error.getCode());

        assertTrue(registrationRepository
                .findByReference("BATCH-VALID-01").isEmpty());

        assertEquals(0, registrationRepository.count());

        // sistemot treba da ja otkrie greskata pred da prodolzi so proverka na clenstvoto
        // so never() se potvrduva deka taa proverka ne se izvrsila (ne bila povikana)
        verify(membership).isEligible("C-01");
        verify(membership, never()).isEligible("C-02");
    }
}

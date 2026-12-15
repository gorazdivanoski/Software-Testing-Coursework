package mk.ukim.finki.testing.booking;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties =
        "spring.datasource.url=jdbc:h2:mem:registration_api_it;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
public class RegistrationApiIT {

    @Autowired
    private MockMvc mvc;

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

    private void createWorkshop(String code, boolean open) {
        workshopRepository.saveAndFlush(
                new Workshop(code, "API Testing", open)
        );
    }

    private String json(String reference, String workshopCode, String attendee, String email, String memberId, int tickets) {

        return """
                {
                  "reference": "%s",
                  "workshopCode": "%s",
                  "attendee": "%s",
                  "email": "%s",
                  "memberId": "%s",
                  "tickets": %d
                }
                """.formatted(reference, workshopCode,
                attendee, email, memberId, tickets);
    }

    // Verifies POST registration, HTTP 201, Location, JSON response, and database persistence.
    @Test
    void shouldCreateRegistrationThroughHttp() throws Exception {

        //Arrange
        createWorkshop("API-01", true);
        when(membership.isEligible("C-01")).thenReturn(true);

        //Act and Assert
        mvc.perform(post("/registrations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(
                        "API-REG-01", "API-01", "  Ana  ", "Ana@example.com", "C-01", 2
                ))) // proveruvame sto vrakja serverot
                .andExpect(status().isCreated()) // 201 created
                .andExpect(header().string(
                        "Location", "/registrations/API-REG-01"))
                .andExpect(jsonPath("$.id").isNumber()) // json proverki
                .andExpect(jsonPath("$.reference").value("API-REG-01"))
                .andExpect(jsonPath("$.workshopCode").value("API-01"))
                .andExpect(jsonPath("$.attendee").value("Ana"))
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andExpect(jsonPath("$.memberId").value("C-01"))
                .andExpect(jsonPath("$.tickets").value(2));


        // Check database state
        Registration saved = registrationRepository.findByReference("API-REG-01").orElseThrow();

        assertEquals("Ana", saved.getAttendee());
        assertEquals("ana@example.com", saved.getEmail());
        assertEquals(2, saved.getTickets());
    }

    // Verifies GET retrieval with HTTP 200 and HTTP 404 for missing registrations.
    @Test
    void shouldFindRegistrationAndReturn404WhenMissing() throws Exception {

        // Arrange
        createWorkshop("API-02", true);
        when(membership.isEligible("C-01")).thenReturn(true);

        bookingService.register(new BookingRequest(
                "API-REG-02", "API-02", "Marko",
                "marko@example.com", "C-01", 1
        ));

        // Existing registration
        mvc.perform(get("/registrations/API-REG-02"))
                .andExpect(status().isOk()) // 200 ok
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.reference").value("API-REG-02"))
                .andExpect(jsonPath("$.workshopCode").value("API-02"))
                .andExpect(jsonPath("$.attendee").value("Marko"));

        // Unknown registration
        mvc.perform(get("/registrations/UNKNOWN-999"))
                .andExpect(status().isNotFound()) // 404 not found
                .andExpect(jsonPath("$.code")
                        .value("REGISTRATION_NOT_FOUND"));
    }

    // Verifies HTTP 400 for invalid input, malformed JSON, and empty batches.
    @Test
    void shouldRejectInvalidAndMalformedRequests() throws Exception {

        // Arrange
        createWorkshop("API-03", true);

        // Invalid email
        mvc.perform(post("/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(
                                "API-BAD-01", "API-03",
                                "Ana", " ana@example.com", "C-01", 2
                        )))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        // Malformed JSON
        mvc.perform(post("/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        // Invalid batch size
        mvc.perform(post("/registrations/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        assertEquals(0, registrationRepository.count());
        verifyNoInteractions(membership);
    }

    // Verifies successful HTTP batch registration with preserved order and persisted data.
    @Test
    void shouldCreateBatchInInputOrder() throws Exception {

        // Arrange
        createWorkshop("API-04", true);
        when(membership.isEligible("C-01")).thenReturn(true);

        String body = "["
                + json("API-BATCH-01", "API-04",
                        "Ana", "ana@example.com", "C-01", 2)
                + "," +
                json("API-BATCH-02", "API-04",
                        "Marko", "marko@example.com", "C-01", 1)
                + "]";

        // Act and Assert
        mvc.perform(post("/registrations/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated()) // 201
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].reference")
                        .value("API-BATCH-01"))
                .andExpect(jsonPath("$[1].id").isNumber())
                .andExpect(jsonPath("$[1].reference")
                        .value("API-BATCH-02"));

        assertEquals(2, registrationRepository.count());
    }

    // Verifies correct HTTP statuses and error codes for business failures and conflicts.
    @Test
    void shouldMapBusinessErrorsToHttpStatuses() throws Exception {

        // Arrange
        createWorkshop("API-05", true);
        createWorkshop("API-CLOSED", false);

        // Missing workshop -> 404
        mvc.perform(post("/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(
                                "API-MISSING", "UNKNOWN-WS",
                                "Ana", "ana@example.com", "C-01", 1
                        )))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("WORKSHOP_NOT_FOUND"));

        // Closed workshop -> 409
        mvc.perform(post("/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(
                                "API-CLOSED-REG", "API-CLOSED",
                                "Ana", "ana@example.com", "C-01", 1
                        )))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("WORKSHOP_CLOSED"));

        // Ineligible member -> 422
        when(membership.isEligible("C-02")).thenReturn(false);

        mvc.perform(post("/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(
                                "API-INELIGIBLE", "API-05",
                                "Ana", "ana@example.com", "C-02", 1
                        )))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code")
                        .value("MEMBER_INELIGIBLE"));

        // Duplicate registration -> 409
        when(membership.isEligible("C-01")).thenReturn(true);

        String original = json(
                "API-DUP-01", "API-05",
                "Ana", "ana@example.com", "C-01", 1
        );

        mvc.perform(post("/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(original))
                .andExpect(status().isCreated());

        mvc.perform(post("/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(
                                "API-DUP-01", "API-05",
                                "Marko", "marko@example.com", "C-01", 2
                        )))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DATA_CONFLICT"));

        assertEquals(1, registrationRepository.count());

        Registration saved = registrationRepository
                .findByReference("API-DUP-01")
                .orElseThrow();

        assertEquals("Ana", saved.getAttendee());
        assertEquals(1, saved.getTickets());
    }
}

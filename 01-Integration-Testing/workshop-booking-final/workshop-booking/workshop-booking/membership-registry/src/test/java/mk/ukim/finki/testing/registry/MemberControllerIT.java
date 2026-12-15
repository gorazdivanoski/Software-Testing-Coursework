package mk.ukim.finki.testing.registry;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(MemberController.class)
public class MemberControllerIT {

    @Autowired
    private MockMvc mvc;

    // Verifies HTTP 200 and correct JSON fields for eligible and ineligible members.
    @Test
    void shouldReturnCorrectMemberContracts() throws Exception {

        // Eligible member
        mvc.perform(get("/members/C-01")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.memberId").isString())
                .andExpect(jsonPath("$.memberId").value("C-01"))
                .andExpect(jsonPath("$.eligible").isBoolean())
                .andExpect(jsonPath("$.eligible").value(true));

        // Ineligible member
        mvc.perform(get("/members/C-02")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value("C-02"))
                .andExpect(jsonPath("$.eligible").isBoolean())
                .andExpect(jsonPath("$.eligible").value(false));
    }

    // Verifies HTTP 404 and MEMBER_NOT_FOUND for an unknown member.
    @Test
    void shouldReturn404ForUnknownMember() throws Exception {

        mvc.perform(get("/members/UNKNOWN-999")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").isString())
                .andExpect(jsonPath("$.code").value(
                        "MEMBER_NOT_FOUND"));
    }

}

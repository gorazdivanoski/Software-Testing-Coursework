package mk.ukim.finki.ui.support;

import java.util.UUID;

public record UserData(
        String username,
        String password,
        String role,
        String status
) {

    public static UserData unique() {

        String id = UUID.randomUUID().toString()
                .replace("-", "");

        return new UserData(
                "finki_" + id,
                "Aa1!" + id,
                "ESS",
                "Disabled"
        );
    }
}

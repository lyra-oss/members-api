package edu.lyra.members.api.cucumber;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.config.InstancioSupport;
import edu.lyra.members.api.kid.domain.Kid;
import org.instancio.Instancio;

import static org.instancio.Select.field;

public final class Kids {

    private Kids() {}

    // A kid of that parent, not enrolled anywhere, ready to be saved.
    public static Kid newKid(final String name, final String surname, final String birthdate, final UUID parentId) {
        //@formatter:off
        return InstancioSupport.ignoringAuditableFields(
                        Instancio.of(Kid.class)
                                 .ignore(field(Kid.class, "id"))
                                 .ignore(field(Kid.class, "classroomId")))
                .set(field(Kid.class, "name"), name)
                .set(field(Kid.class, "surname"), surname)
                .set(field(Kid.class, "birthdate"), LocalDate.parse(birthdate))
                .set(field(Kid.class, "parentId"), parentId)
                .create();
        //@formatter:on
    }

}

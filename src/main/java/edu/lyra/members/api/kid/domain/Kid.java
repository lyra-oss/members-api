package edu.lyra.members.api.kid.domain;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.config.jpa.Auditable;
import edu.lyra.members.api.config.jpa.ListOrder;
import edu.lyra.members.api.config.jpa.SortKey;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * A child registered in Lyra, with a parent and optionally a classroom, both referenced by id.
 *
 * @author Esteban Cristóbal Rodríguez
 * @see Auditable
 */
@Getter
@ToString
@NoArgsConstructor
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(
        name = "KIDS",
        uniqueConstraints = @UniqueConstraint(name = "UK_KIDS_PARENT_NAME_BIRTHDATE",
                                       columnNames = { "PARENT_ID", "NAME", "BIRTHDATE" }),
        indexes = @Index(name = "IDX_KIDS_CLASSROOM_ID", columnList = "CLASSROOM_ID")
)
public class Kid
        extends Auditable {

    /** The usual order of a list of them. */
    public static final ListOrder ORDER =
            ListOrder.by("name", "surname").alsoSortableBy("birthdate").withSortKeys("name", "surname");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "ID", nullable = false, updatable = false)
    private UUID id;

    @Setter
    @Column(name = "NAME", length = 100, nullable = false)
    private String name;

    /** {@link #name} as lists sort it ({@link SortKey}). */
    @ToString.Exclude
    @Column(name = "NAME_ORDER", length = 200, nullable = false)
    private @Nullable String nameOrder;

    @Setter
    @Column(name = "SURNAME", length = 100, nullable = false)
    private String surname;

    /** {@link #surname} as lists sort it ({@link SortKey}). */
    @ToString.Exclude
    @Column(name = "SURNAME_ORDER", length = 200, nullable = false)
    private @Nullable String surnameOrder;

    @Setter
    @Column(name = "BIRTHDATE", nullable = false)
    private LocalDate birthdate;

    @Setter
    @Column(name = "PARENT_ID", nullable = false)
    private UUID parentId;

    @Setter
    @Column(name = "CLASSROOM_ID")
    private @Nullable UUID classroomId;

    @PrePersist
    @PreUpdate
    void keyTheNames() {
        this.nameOrder = SortKey.of(this.name);
        this.surnameOrder = SortKey.of(this.surname);
    }

}

package edu.lyra.members.api.adult.domain;

import java.util.UUID;

import edu.lyra.members.api.config.jpa.Auditable;
import edu.lyra.members.api.config.jpa.ListOrder;
import edu.lyra.members.api.config.jpa.SortKey;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.ColumnDefault;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * A human known to Lyra, flagged with the roles they perform: parent, teacher, both or none. Its {@link #id} is the
 * identity provider's subject claim.
 *
 * <p>The flags say what an adult is <em>eligible</em> for: only a parent can have kids, and only a teacher can be
 * staff at a school, tutor a classroom or teach in one.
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
        name = "ADULTS",
        uniqueConstraints = @UniqueConstraint(name = "UK_ADULTS_EMAIL", columnNames = "EMAIL"),
        // The lists of parents and of teachers, in their usual order: a page is read without the other adults.
        indexes = {
                @Index(name = "IDX_ADULTS_PARENT", columnList = "PARENT, NAME_ORDER, SURNAME_ORDER"),
                @Index(name = "IDX_ADULTS_TEACHER", columnList = "TEACHER, NAME_ORDER, SURNAME_ORDER")
        }
)
public class Adult
        extends Auditable {

    private static final String SURNAME_FIELD = "surname";

    /** The usual order of a list of them, which a caller who may not see the e-mail addresses cannot sort by them. */
    public static final ListOrder ORDER_WITHOUT_MAIL =
            ListOrder.by("name", SURNAME_FIELD).withSortKeys("name", SURNAME_FIELD);

    /** The usual order of a list of them. */
    public static final ListOrder ORDER =
            ORDER_WITHOUT_MAIL.alsoSortableBy("mail").withSortKeys("name", SURNAME_FIELD, "mail");

    @Setter
    @Id
    @Column(name = "ID", nullable = false)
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
    @Column(name = "EMAIL", length = 200, nullable = false)
    private String mail;

    /** {@link #mail} as lists sort it ({@link SortKey}). */
    @ToString.Exclude
    @Column(name = "EMAIL_ORDER", length = 200, nullable = false)
    private @Nullable String mailOrder;

    @Setter
    @Column(name = "PARENT", nullable = false)
    private boolean parent;

    @Setter
    @Column(name = "TEACHER", nullable = false)
    private boolean teacher;

    /** Whether an admin took the parent role away, so that only an admin gives it back. */
    @Setter
    @Column(name = "PARENT_REVOKED", nullable = false)
    @ColumnDefault("false")
    private boolean parentRevoked;

    /** Whether an admin took the teacher role away, so that only an admin gives it back. */
    @Setter
    @Column(name = "TEACHER_REVOKED", nullable = false)
    @ColumnDefault("false")
    private boolean teacherRevoked;

    @Builder
    private Adult(
            final UUID id,
            final String name,
            final String surname,
            final String mail,
            final boolean parent,
            final boolean teacher
    ) {
        this.id      = id;
        this.name    = name;
        this.surname = surname;
        this.mail    = mail;
        this.parent  = parent;
        this.teacher = teacher;
    }

    @PrePersist
    @PreUpdate
    void keyTheTexts() {
        this.nameOrder = SortKey.of(this.name);
        this.surnameOrder = SortKey.of(this.surname);
        this.mailOrder = SortKey.of(this.mail);
    }

}

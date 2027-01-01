package edu.lyra.members.api.school.domain;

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
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * A school, the shared organizational anchor for its classrooms and teachers. It may have a director, who is a member
 * of its staff, referenced by their adult id.
 *
 * <p>Those {@link Classroom}s and {@link StaffMember}s are deliberately not mapped as collections here: they are
 * reached through {@code ClassroomRepository} and
 * {@code StaffMemberRepository}, which page and order them, instead of being loaded
 * whole into this entity.
 *
 * @author Esteban Cristóbal Rodríguez
 * @see Auditable
 */
@Getter
@ToString
@NoArgsConstructor
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "SCHOOLS")
public class School
        extends Auditable {

    /** The usual order of a list of them. */
    public static final ListOrder ORDER =
            ListOrder.by("name").withSortKeys("name");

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
    @Column(name = "DIRECTOR_ID")
    private @Nullable UUID directorId;

    @PrePersist
    @PreUpdate
    void keyTheNames() {
        this.nameOrder = SortKey.of(this.name);
    }

}

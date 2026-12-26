package edu.lyra.members.api.school.domain;

import java.util.UUID;

import edu.lyra.members.api.config.jpa.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * The assignment of a teacher to the {@link School} they work at. Its id is the teacher's adult id, so a teacher
 * works at one school at most.
 *
 * @author Esteban Cristóbal Rodríguez
 * @see Auditable
 */
@Getter
@ToString
@NoArgsConstructor
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "STAFF_MEMBERS", indexes = @Index(name = "IDX_STAFF_MEMBERS_SCHOOL_ID", columnList = "SCHOOL_ID"))
public class StaffMember
        extends Auditable {

    @Id
    @Column(name = "ID", nullable = false, updatable = false)
    private UUID id;

    @Setter
    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "SCHOOL_ID", nullable = false, foreignKey = @ForeignKey(name = "FK_STAFF_MEMBERS_SCHOOL"))
    private School school;

    @Builder
    private StaffMember(final UUID id, final School school) {
        this.id     = id;
        this.school = school;
    }

}

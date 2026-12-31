package edu.lyra.members.api.school.domain;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.config.jpa.Auditable;
import edu.lyra.members.api.config.jpa.ListOrder;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.ToString.Exclude;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * A single course/group at a {@link School}, with an optional tutor and a teaching staff.
 *
 * <p>The tutor and the teaching staff are {@code Adult}s with the teacher role, referenced by id only.
 *
 * <p>The kids enrolled in it are not known here: the {@code kid} module refers to the classroom by id.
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
        name = "CLASSROOMS",
        uniqueConstraints = @UniqueConstraint(name = "UK_CLASSROOMS_SCHOOL_COURSE_GROUP",
                                       columnNames = { "SCHOOL_ID", "COURSE", "GROUP_NAME" }),
        indexes = @Index(name = "IDX_CLASSROOMS_TUTOR_ID", columnList = "TUTOR_ID")
)
public class Classroom
        extends Auditable {

    /** The usual order of a list of them. */
    public static final ListOrder ORDER = ListOrder.by("course", "group");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "ID", nullable = false, updatable = false)
    private UUID id;

    @Setter
    @Column(name = "COURSE", length = 1, nullable = false)
    private int course;

    @Setter
    @Column(name = "GROUP_NAME", length = 1, nullable = false)
    private String group;

    @Setter
    @Exclude
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "SCHOOL_ID", nullable = false, foreignKey = @ForeignKey(name = "FK_CLASSROOMS_SCHOOL"))
    private School school;

    @Setter
    @Column(name = "TUTOR_ID")
    private @Nullable UUID tutorId;

    @Exclude
    @Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "CLASSROOM_TEACHERS",
            joinColumns = @JoinColumn(name = "CLASSROOM_ID",
                                      foreignKey = @ForeignKey(name = "FK_CLASSROOM_TEACHERS_CLASSROOM")),
            indexes = @Index(name = "IDX_CLASSROOM_TEACHERS_TEACHER_ID", columnList = "TEACHER_ID")
    )
    @Column(name = "TEACHER_ID", nullable = false)
    private Set<UUID> teacherIds = new HashSet<>();

}

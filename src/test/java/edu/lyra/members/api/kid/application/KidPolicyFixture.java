package edu.lyra.members.api.kid.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.school.ClassroomDirectory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static java.util.UUID.randomUUID;

import static org.instancio.Instancio.of;
import static org.instancio.Select.field;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
abstract class KidPolicyFixture {

    @Mock
    AdultDirectory adultDirectory;

    @Mock
    ClassroomDirectory classroomDirectory;

    KidPolicy             policy;
    KidAssociationsPolicy associations;

    @BeforeEach
    void setUp() {
        final KidRoles roles = new KidRoles(this.classroomDirectory);
        this.associations = new KidAssociationsPolicy(roles);
        this.policy = new KidPolicy(this.adultDirectory, roles, this.associations);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    UUID aClassroomWithTutor(final UUID tutorId) {
        final UUID classroomId = randomUUID();
        lenient().when(this.classroomDirectory.tutorOf(classroomId)).thenReturn(Optional.ofNullable(tutorId));
        return classroomId;
    }

    static Kid aKid(final UUID parentId, final UUID classroomId) {
        //@formatter:off
        return of(Kid.class).set(field(Kid.class, "parentId"), parentId)
                            .set(field(Kid.class, "classroomId"), classroomId)
                            .create();
        //@formatter:on
    }

    static UpdateKidCommand newName() {
        return new UpdateKidCommand("New", null, null, null, null);
    }

    static UpdateKidCommand moveTo(final UUID classroomId) {
        return new UpdateKidCommand(null, null, null, null, classroomId);
    }

    UUID aClassroomDirectedBy(final UUID directorId) {
        final UUID classroomId = this.aClassroomWithTutor(randomUUID());
        lenient().when(this.classroomDirectory.isDirectedBy(classroomId, directorId)).thenReturn(true);
        return classroomId;
    }

    static Kid aKidCreatedBy(final UUID creatorId, final UUID parentId) {
        final Kid kid = new Kid();
        ReflectionTestUtils.setField(kid, "id", randomUUID());
        ReflectionTestUtils.setField(kid, "createdBy", creatorId.toString());
        kid.setParentId(parentId);
        return kid;
    }

}

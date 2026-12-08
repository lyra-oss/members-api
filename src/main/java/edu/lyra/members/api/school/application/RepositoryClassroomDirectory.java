package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.school.ClassroomDirectory;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
class RepositoryClassroomDirectory
        implements ClassroomDirectory {

    private final ClassroomRepository classroomRepository;

    @Override
    public boolean exists(final UUID classroomId) {
        return this.classroomRepository.existsById(classroomId);
    }

    @Override
    public Optional<UUID> tutorOf(final UUID classroomId) {
        return this.classroomRepository.findById(classroomId).map(Classroom::getTutorId);
    }

    @Override
    public Set<UUID> classroomsTaughtOrTutoredBy(final UUID teacherId) {
        return this.classroomRepository.findIdsByTutorIdOrTeacherIds(teacherId);
    }

}

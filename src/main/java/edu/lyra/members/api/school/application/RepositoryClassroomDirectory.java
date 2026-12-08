package edu.lyra.members.api.school.application;

import java.util.Optional;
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
    public boolean lockIfExists(final UUID classroomId) {
        return this.classroomRepository.findForShare(classroomId).isPresent();
    }

    @Override
    public Optional<UUID> tutorOf(final UUID classroomId) {
        return this.classroomRepository.findById(classroomId).map(Classroom::getTutorId);
    }

    @Override
    public boolean belongsTo(final UUID classroomId, final UUID schoolId) {
        return this.classroomRepository.existsByIdAndSchoolId(classroomId, schoolId);
    }

    @Override
    public boolean isTaughtOrTutoredBy(final UUID classroomId, final UUID teacherId) {
        return this.classroomRepository.isTaughtOrTutoredBy(classroomId, teacherId);
    }

    @Override
    public boolean isDirectedBy(final UUID classroomId, final UUID personId) {
        return this.classroomRepository.isDirectedBy(classroomId, personId);
    }

}

package edu.lyra.members.api.classroom.rest;

import java.util.UUID;

import edu.lyra.members.api.classroom.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface ClassroomMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "teacherIds", ignore = true)
    @Mapping(target = "school", source = "resolvedSchool")
    @Mapping(target = "tutorId", source = "resolvedTutorId")
    Classroom toEntity(ClassroomRequest request, School resolvedSchool, UUID resolvedTutorId);

    ClassroomModel toModel(Classroom classroom);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "school", ignore = true)
    @Mapping(target = "tutorId", ignore = true)
    @Mapping(target = "teacherIds", ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(ClassroomPatchRequest request, @MappingTarget Classroom classroom);

}

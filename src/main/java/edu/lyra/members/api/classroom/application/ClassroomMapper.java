package edu.lyra.members.api.classroom.application;

import edu.lyra.members.api.classroom.domain.Classroom;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface ClassroomMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "school", ignore = true)
    @Mapping(target = "tutorId", ignore = true)
    @Mapping(target = "teacherIds", ignore = true)
    Classroom toEntity(CreateClassroomCommand command);

    ClassroomView toView(Classroom classroom);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "school", ignore = true)
    @Mapping(target = "tutorId", ignore = true)
    @Mapping(target = "teacherIds", ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(UpdateClassroomCommand command, @MappingTarget Classroom classroom);

}

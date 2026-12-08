package edu.lyra.members.api.classroom.rest;

import edu.lyra.members.api.classroom.application.ClassroomView;
import edu.lyra.members.api.classroom.application.CreateClassroomCommand;
import edu.lyra.members.api.classroom.application.UpdateClassroomCommand;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface ClassroomRestMapper {

    CreateClassroomCommand toCommand(ClassroomRequest request);

    UpdateClassroomCommand toCommand(ClassroomPatchRequest request);

    ClassroomModel toModel(ClassroomView classroom);

}

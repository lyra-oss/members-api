package edu.lyra.members.api.school.rest;

import edu.lyra.members.api.person.PersonSummary;
import edu.lyra.members.api.school.application.SchoolCommand;
import edu.lyra.members.api.school.application.SchoolView;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface SchoolRestMapper {

    SchoolCommand toCommand(SchoolRequest request);

    SchoolModel toModel(SchoolView school);

    TeacherSummaryModel toTeacherModel(PersonSummary teacher);

}

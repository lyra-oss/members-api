package edu.lyra.members.api.person.rest;

import edu.lyra.members.api.person.application.PersonView;
import edu.lyra.members.api.person.application.RegisterPersonCommand;
import edu.lyra.members.api.person.application.UpdatePersonCommand;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface PersonRestMapper {

    RegisterPersonCommand toCommand(ParentRequest request);

    RegisterPersonCommand toCommand(TeacherRequest request);

    UpdatePersonCommand toCommand(ParentPatchRequest request);

    UpdatePersonCommand toCommand(TeacherPatchRequest request);

    PersonModel toPersonModel(PersonView person);

    ParentModel toParentModel(PersonView parent);

    TeacherModel toTeacherModel(PersonView teacher);

}

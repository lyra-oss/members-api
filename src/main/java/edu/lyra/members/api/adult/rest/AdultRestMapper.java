package edu.lyra.members.api.adult.rest;

import edu.lyra.members.api.adult.application.AdultView;
import edu.lyra.members.api.adult.application.RegisterAdultCommand;
import edu.lyra.members.api.adult.application.UpdateAdultCommand;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface AdultRestMapper {

    RegisterAdultCommand toCommand(ParentRequest request);

    RegisterAdultCommand toCommand(TeacherRequest request);

    UpdateAdultCommand toCommand(ParentPatchRequest request);

    UpdateAdultCommand toCommand(TeacherPatchRequest request);

    AdultModel toAdultModel(AdultView adult);

    ParentModel toParentModel(AdultView parent);

    TeacherModel toTeacherModel(AdultView teacher);

}

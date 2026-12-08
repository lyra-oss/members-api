package edu.lyra.members.api.kid.rest;

import edu.lyra.members.api.kid.application.CreateKidCommand;
import edu.lyra.members.api.kid.application.KidView;
import edu.lyra.members.api.kid.application.UpdateKidCommand;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface KidRestMapper {

    CreateKidCommand toCommand(KidRequest request);

    UpdateKidCommand toCommand(KidPatchRequest request);

    KidModel toModel(KidView kid);

}

package edu.lyra.members.api.school.application;

import edu.lyra.members.api.school.domain.School;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface SchoolMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "directorId", ignore = true)
    School toEntity(SchoolCommand command);

    SchoolView toView(School school);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "directorId", ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(SchoolCommand command, @MappingTarget School school);

}

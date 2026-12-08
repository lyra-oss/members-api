package edu.lyra.members.api.person.application;

import edu.lyra.members.api.person.PersonSummary;
import edu.lyra.members.api.person.domain.Person;
import org.mapstruct.BeanMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface PersonMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "parent", ignore = true)
    @Mapping(target = "teacher", ignore = true)
    @BeanMapping(builder = @Builder(disableBuilder = true))
    Person toEntity(RegisterPersonCommand command);

    PersonView toView(Person person);

    PersonSummary toSummary(Person person);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "parent", ignore = true)
    @Mapping(target = "teacher", ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(UpdatePersonCommand command, @MappingTarget Person person);

}

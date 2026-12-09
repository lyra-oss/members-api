package edu.lyra.members.api.adult.application;

import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.adult.domain.Adult;
import org.mapstruct.BeanMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
interface AdultMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "parent", ignore = true)
    @Mapping(target = "teacher", ignore = true)
    @BeanMapping(builder = @Builder(disableBuilder = true))
    Adult toEntity(RegisterAdultCommand command);

    AdultView toView(Adult adult);

    AdultSummary toSummary(Adult adult);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "parent", ignore = true)
    @Mapping(target = "teacher", ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(UpdateAdultCommand command, @MappingTarget Adult adult);

}

package com.stockapp.demo.mapper;

import com.stockapp.demo.model.Entrepot;
import com.stockapp.demo.dto.EntrepotDto;
import org.mapstruct.*;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE, componentModel = MappingConstants.ComponentModel.SPRING)
public interface EntrepotMapper {
    Entrepot toEntity(EntrepotDto entrepotDto);

    EntrepotDto toDto(Entrepot entrepot);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    Entrepot partialUpdate(EntrepotDto entrepotDto, @MappingTarget Entrepot entrepot);
}
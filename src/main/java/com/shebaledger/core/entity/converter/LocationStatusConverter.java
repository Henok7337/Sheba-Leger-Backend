package com.shebaledger.core.entity.converter;

import com.shebaledger.core.entity.Location;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = false)
public class LocationStatusConverter implements AttributeConverter<Location.LocationStatus, String> {

    @Override
    public String convertToDatabaseColumn(Location.LocationStatus attribute) {
        return attribute != null ? attribute.name() : null;
    }

    @Override
    public Location.LocationStatus convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.getChars().length == 0 || dbData.trim().isEmpty()) {
            return Location.LocationStatus.ACTIVE;
        }

        try {
            return Location.LocationStatus.valueOf(dbData.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return Location.LocationStatus.ACTIVE;
        }
    }
}

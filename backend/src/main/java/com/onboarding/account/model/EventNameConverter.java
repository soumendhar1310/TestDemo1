package com.onboarding.account.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class EventNameConverter implements AttributeConverter<EventName, String> {
  @Override
  public String convertToDatabaseColumn(EventName attribute) {
    return attribute == null ? null : attribute.value();
  }

  @Override
  public EventName convertToEntityAttribute(String dbData) {
    return dbData == null ? null : EventName.fromValue(dbData);
  }
}

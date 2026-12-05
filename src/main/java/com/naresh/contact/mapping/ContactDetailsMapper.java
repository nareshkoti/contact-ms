package com.naresh.contact.mapping;

import com.naresh.contact.dto.ContactDetailsDTO;
import com.naresh.contact.model.ContactDetails;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper
public interface ContactDetailsMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "lastModifiedBy", ignore = true)
    @Mapping(target = "createdDate", ignore = true)
    @Mapping(target = "lastModifiedDate", ignore = true)
    @Mapping(source = "emailId", target = "email")
    @Mapping(source = "name", target = "fullName")
    ContactDetails toContactDetails(ContactDetailsDTO contactDetailsDTO);

    @AfterMapping
    default void setUserDetails(ContactDetailsDTO contactDetailsDTO, @MappingTarget ContactDetails contactDetails) {
        contactDetails.setCreatedBy("UI");
        contactDetails.setLastModifiedBy("UI");
    }

    @Mapping(source = "email", target = "emailId")
    @Mapping(source = "fullName", target = "name")
    ContactDetailsDTO toContactDetailsDTO(ContactDetails contactDetails);
}

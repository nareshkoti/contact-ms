package com.naresh.contact.model;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Table(name = "CONTACT_DETAILS")
@Data
@EqualsAndHashCode(callSuper = true)
@AttributeOverride(name = "id", column = @Column(name = "CONTACT_ID"))
public class ContactDetails extends History {

    private String fullName;

    private String mobileNumber;

    private String email;
}

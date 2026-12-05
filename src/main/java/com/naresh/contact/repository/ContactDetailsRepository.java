package com.naresh.contact.repository;

import com.naresh.contact.model.ContactDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface ContactDetailsRepository extends JpaSpecificationExecutor<ContactDetails>, JpaRepository<ContactDetails, Long> {

    Optional<ContactDetails> findByFullName(String fullName);
}

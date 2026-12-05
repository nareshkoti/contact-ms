package com.naresh.contact.service;

import com.naresh.contact.dto.ContactDetailsDTO;
import com.naresh.contact.dto.PageData;

import java.util.List;

public interface ContactDetailsService {

    ContactDetailsDTO save(final ContactDetailsDTO contactDetailsDTO);

    void update(ContactDetailsDTO contactDetails);

    ContactDetailsDTO findById(Long id);

    List<ContactDetailsDTO> findAll(PageData pageData);
}
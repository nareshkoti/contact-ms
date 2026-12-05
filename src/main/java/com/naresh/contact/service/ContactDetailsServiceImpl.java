package com.naresh.contact.service;

import com.naresh.contact.dto.ContactDetailsDTO;
import com.naresh.contact.dto.PageData;
import com.naresh.contact.mapping.ContactDetailsMapper;
import com.naresh.contact.model.ContactDetails;
import com.naresh.contact.repository.ContactDetailsRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class ContactDetailsServiceImpl implements ContactDetailsService {

    private final ContactDetailsRepository contactDetailsRepository;

    private final ContactDetailsMapper contactDetailsMapper;

    @CacheEvict(value = "contactsPage", allEntries = true)
    @Override
    @Transactional
    public ContactDetailsDTO save(final ContactDetailsDTO contactDetailsDTO) {
        log.info("Saving contact details: {}", contactDetailsDTO);
        ContactDetails savedEntity = Optional.ofNullable(contactDetailsDTO)
                .map(contactDetailsMapper::toContactDetails)
                .map(contactDetailsRepository::save)
                .orElseThrow(() -> new IllegalArgumentException("ContactDetailsDTO cannot be null"));
        log.info("Saved contact details with id: {}", savedEntity.getId());
        return contactDetailsMapper.toContactDetailsDTO(savedEntity);
    }

    @Caching(evict = {
            @CacheEvict(value = "contacts", allEntries = true),
            @CacheEvict(value = "contactsPage", allEntries = true)
    })
    @Override
    @Transactional
    public void update(ContactDetailsDTO contactDetailsDTO) {
        log.info("Updating contact details: {}", contactDetailsDTO);
        contactDetailsRepository.findByFullName(contactDetailsDTO.name())
                .ifPresentOrElse(contact -> {
                    contact.setMobileNumber(contactDetailsDTO.mobileNumber());
                    contact.setEmail(contactDetailsDTO.emailId());
                }, () -> {
                    throw new RuntimeException("Contact details not found: " + contactDetailsDTO.name());
                });
        log.info("Updated contact details: {}", contactDetailsDTO);
    }

    @Cacheable(value = "contacts", key = "#id")
    @Override
    @Transactional
    public ContactDetailsDTO findById(Long id) {
        log.info("Finding contact details: {}", id);
        return contactDetailsRepository.findById(id)
                .map(contactDetailsMapper::toContactDetailsDTO)
                .orElseThrow(() -> new RuntimeException("Contact details not found for id: " + id));
    }

    @Cacheable(
            value = "contactsPage",
            key = "#pageData.pageNo() + '-' + #pageData.pageSize() + '-' + #pageData.sortProperty()"
    )
    @Override
    @Transactional
    public List<ContactDetailsDTO> findAll(PageData pageData) {
        log.info("Finding contact details: {}, {}, {}", pageData.pageNo(), pageData.pageSize(), pageData.sortProperty());
        PageRequest pageRequest = PageRequest.of(
                pageData.pageNo(),
                pageData.pageSize(),
                Sort.by(Sort.Direction.DESC, pageData.sortProperty())
        );
        return contactDetailsRepository.findAll(pageRequest)
                .stream()
                .map(contactDetailsMapper::toContactDetailsDTO)
                .toList();
    }
}
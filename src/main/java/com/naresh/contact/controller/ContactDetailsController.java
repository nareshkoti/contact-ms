package com.naresh.contact.controller;

import com.naresh.contact.dto.ContactDetailsDTO;
import com.naresh.contact.dto.PageData;
import com.naresh.contact.service.ContactDetailsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/contact/v1")
@Tag(name = "Contact API", description = "This API is used for Contact management.")
@RequiredArgsConstructor
@Slf4j
public class ContactDetailsController {

    private final ContactDetailsService contactDetailsService;

    @PostMapping
    @Operation(summary = "This is used to save the contact", description = "This operation saves the contact details")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Up on successful saving the contact, 201 response code will be returned"),
            @ApiResponse(responseCode = "400", description = "400 will be returned if there are any validation error"),
            @ApiResponse(responseCode = "500", description = "500 will be returned if there are any server processing error")
    })
    @ResponseStatus(HttpStatus.CREATED)
    public void saveContactDetails(@RequestBody @Valid ContactDetailsDTO contactDetailsDTO) {

        log.info("Saving contact details for {}", contactDetailsDTO);
        contactDetailsService.save(contactDetailsDTO);
        log.info("Saved contact details for {}", contactDetailsDTO);
    }

    @PutMapping
    @Operation(summary = "This is used to update the contact", description = "This operation updates the contact details")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Up on successful updating the contact, 204 response code will be returned"),
            @ApiResponse(responseCode = "400", description = "400 will be returned if there are any validation error"),
            @ApiResponse(responseCode = "500", description = "500 will be returned if there are any server processing error")
    })
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateContactDetails(@RequestBody @Valid ContactDetailsDTO contactDetailsDTO) {
        log.info("Updating contact details for {}", contactDetailsDTO);
        contactDetailsService.update(contactDetailsDTO);
        log.info("Updated contact details for {}", contactDetailsDTO);

    }

    @PostMapping("/all")
    @Operation(summary = "This is used to fetch all the contact details page by page", description = "This is used to fetch all the contact details page by page")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "This operation is used fetch all the contact details page by page"),
            @ApiResponse(responseCode = "400", description = "400 will be returned if there are any validation error"),
            @ApiResponse(responseCode = "500", description = "500 will be returned if there are any server processing error")
    })
    public List<ContactDetailsDTO> getAllContactDetails(@RequestBody @Valid PageData pageData) {
        log.info("Fetching all the contact details page by page data {}", pageData);

        return contactDetailsService.findAll(pageData);
    }

    @GetMapping("/byId")
    @Operation(summary = "This is used to fetch all the contact details by id", description = "This is used to fetch all the contact details by id")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "This operation is used fetch the contact details by id"),
            @ApiResponse(responseCode = "400", description = "400 will be returned if there are any validation error"),
            @ApiResponse(responseCode = "500", description = "500 will be returned if there are any server processing error")
    })
    public ContactDetailsDTO getContactById(@RequestParam(name = "contact_id") Long id) {
        log.info("Fetching contact details by id {}", id);

        return contactDetailsService.findById(id);
    }
}

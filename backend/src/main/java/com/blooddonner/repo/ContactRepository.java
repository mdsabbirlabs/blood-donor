package com.blooddonner.repo;

import com.blooddonner.model.ContactRequest;
import org.springframework.stereotype.Component;

@Component
public class ContactRepository extends JsonFileRepository<ContactRequest> {
    public ContactRepository() { super("contacts", ContactRequest.class); }
}

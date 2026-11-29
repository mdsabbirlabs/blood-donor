package com.blooddonner.repo;

import com.blooddonner.model.ReceiverRequest;
import org.springframework.stereotype.Component;

@Component
public class ReceiverRepository extends JsonFileRepository<ReceiverRequest> {
    public ReceiverRepository() { super("receivers", ReceiverRequest.class); }
}

package com.blooddonner.repo;

import com.blooddonner.model.DonorProfile;
import org.springframework.stereotype.Component;

@Component
public class DonorRepository extends JsonFileRepository<DonorProfile> {
    public DonorRepository() { super("donors", DonorProfile.class); }
}

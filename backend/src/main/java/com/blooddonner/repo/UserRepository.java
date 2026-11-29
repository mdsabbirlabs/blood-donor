package com.blooddonner.repo;

import com.blooddonner.model.User;
import org.springframework.stereotype.Component;

@Component
public class UserRepository extends JsonFileRepository<User> {
    public UserRepository() { super("users", User.class); }
}

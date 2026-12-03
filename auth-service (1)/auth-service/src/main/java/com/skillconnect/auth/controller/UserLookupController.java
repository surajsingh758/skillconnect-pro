package com.skillconnect.auth.controller;

import com.skillconnect.auth.dto.UserSummary;
import com.skillconnect.auth.repository.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Lets the UI turn user ids (from chat, analytics, courses) into names. Any logged-in user can call it. */
@RestController
@RequestMapping("/api/users")
public class UserLookupController {

    private static final int MAX_IDS = 50;

    private final UserRepository users;

    public UserLookupController(UserRepository users) {
        this.users = users;
    }

    // GET /api/users/lookup?ids=1,2,3
    @GetMapping("/lookup")
    public List<UserSummary> lookup(@RequestParam List<Long> ids) {
        List<Long> limited = ids.stream().distinct().limit(MAX_IDS).toList();
        return users.findAllById(limited).stream().map(UserSummary::from).toList();
    }
}

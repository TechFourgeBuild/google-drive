package com.googledrive.authservice.controller;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/test")
public class TestController {

    @GetMapping("/protected")
    public String protectedEndpoint() {
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        String currentRole = SecurityContextHolder.getContext().getAuthentication().getAuthorities().toString();
        return "Hi " + currentUser + ", you're authenticated! 🎉"+", role : "+currentRole;
    }

    @GetMapping("/public")
    public String publicEndpoint() {
        return "Who am I ❓❓🤔🤔🤔";
    }
}
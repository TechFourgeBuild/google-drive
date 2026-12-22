package com.googledrive.searchservice.controller;

import com.googledrive.searchservice.dto.SearchResponse;
import com.googledrive.searchservice.service.SearchService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping
    public SearchResponse search(
            @RequestParam("q") @NotBlank @Size(max = 100) String q,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role
    ) {
        return searchService.search(q.trim(), userId, role);
    }

}

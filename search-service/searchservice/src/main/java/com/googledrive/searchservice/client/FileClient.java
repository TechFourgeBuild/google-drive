package com.googledrive.searchservice.client;

import com.googledrive.searchservice.dto.FileResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "file-service")
public interface FileClient {

    @GetMapping("/files/search")
    List<FileResult> search(
            @RequestParam("q") String q,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role
    );
}

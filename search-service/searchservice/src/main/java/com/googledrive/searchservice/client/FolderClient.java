package com.googledrive.searchservice.client;

import com.googledrive.searchservice.dto.FolderResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "folder-service")
public interface FolderClient {

    @GetMapping("/folders/search")
    List<FolderResult> search(@RequestParam("q") String q,
                              @RequestHeader("X-User-Id") Long userId,
                              @RequestHeader("X-User-Role") String role);

}

package com.googledrive.fileservice.service;

import com.googledrive.fileservice.exception.StorageException;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class StorageService {

    @Value("${app.storage.path}")
    private String storagePath;

    private Path root;

    @PostConstruct
    void init() {
        try {
            root = Paths.get(storagePath).toAbsolutePath().normalize();
            Files.createDirectories(root);
        } catch(IOException ex) {
            throw new StorageException("Could not create storage folder: "+storagePath, ex);
        }
    }

    /** Writes File on the disk, and return disk's UUID name */
    public String store(MultipartFile file) {
        if(file == null || file.isEmpty()) {
            throw new StorageException("File is empty");
        }
        String storedName = UUID.randomUUID().toString();
        Path target = resolveSafe(storedName);

        try (InputStream in = file.getInputStream()){
            Files.copy(in, target);
            return storedName;
        } catch (IOException ex) {
            throw new StorageException("Failed to store file",ex);
        }
    }

    /**Download ke liye file ka Resource (stream) deta hai.*/
    public Resource download(String storedName) {
        Path path = resolveSafe(storedName);
        Resource resource = new FileSystemResource(path);
        if (!resource.exists() || !resource.isReadable()) {
            throw new StorageException("File not found on disk");
        }
        return resource;
    }

    /** Disk se file hatata hai (na ho toh koi error nahi). */
    public void delete(String storedName) {
        try {
            Files.deleteIfExists(resolveSafe(storedName));
        } catch (IOException e) {
            throw new StorageException("Failed to delete file",e);
        }
    }

    /** Path traversal se bachav: result hamesha root ke andar hona chahiye. */
    private Path resolveSafe(String storedName) {
        Path path = root.resolve(storedName).normalize();
        if(!path.startsWith(root)) {
            throw new StorageException("Invalid file path");
        }
        return path;
    }
}

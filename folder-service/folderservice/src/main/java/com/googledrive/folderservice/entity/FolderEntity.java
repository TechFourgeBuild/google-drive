package com.googledrive.folderservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "folders")
@NoArgsConstructor @AllArgsConstructor @Getter @Setter @Builder
public class FolderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "foldername", nullable = false)
    private String name;

    private Long parentId;  // if it is 'null' means it is in the 'root'

    @Column(nullable = false)
    private Long ownerId;

    @Column(updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}

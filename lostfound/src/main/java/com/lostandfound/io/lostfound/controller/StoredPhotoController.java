package com.lostandfound.io.lostfound.controller;

import java.time.Duration;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.lostandfound.io.lostfound.util.ReportPhotoStorage;

@RestController
public class StoredPhotoController {
    private final ReportPhotoStorage photos;

    public StoredPhotoController(ReportPhotoStorage photos) {
        this.photos = photos;
    }

    @GetMapping("/uploads/stored/{name}")
    public ResponseEntity<byte[]> photo(@PathVariable String name) {
        if (!name.matches("[a-f0-9-]{36}[.](jpg|png|gif)")) {
            return ResponseEntity.notFound().build();
        }
        return photos.read(name).map(photo -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(photo.contentType()))
                        .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                        .header("X-Content-Type-Options", "nosniff")
                        .body(photo.bytes()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}

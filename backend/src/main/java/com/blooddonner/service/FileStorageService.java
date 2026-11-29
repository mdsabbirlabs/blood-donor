package com.blooddonner.service;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {
    private static final Map<String, String> TYPES = Map.of(
            "image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp", "application/pdf", ".pdf");
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private final Path dir = Paths.get("data/uploads");

    public String save(MultipartFile f) {
        if (f == null || f.isEmpty()) throw new ApiException(400, "ফাইল দিন");
        String ext = TYPES.get(f.getContentType());
        if (ext == null) throw new ApiException(400, "শুধু ছবি (JPG/PNG/WEBP) বা PDF দেওয়া যাবে");
        if (f.getSize() > MAX_BYTES) throw new ApiException(400, "ফাইল সর্বোচ্চ ৫ MB হতে পারবে");
        try {
            Files.createDirectories(dir);
            String name = UUID.randomUUID() + ext;
            Files.copy(f.getInputStream(), dir.resolve(name));
            return name;
        } catch (IOException e) { throw new ApiException(500, "ফাইল সেভ করা যায়নি"); }
    }

    public void delete(String name) {
        if (name == null) return;
        try { Files.deleteIfExists(path(name)); } catch (Exception ignored) { /* file already gone */ }
    }

    public Path path(String name) {
        if (name.contains("/") || name.contains("\\") || name.contains(".."))
            throw new ApiException(400, "ভুল ফাইলের নাম");
        return dir.resolve(name);
    }
}

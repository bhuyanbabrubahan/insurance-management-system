
package com.ims.common.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ims.common.exception.ResourceNotFoundException;

@Service
public class LocalFileStorageService implements FileStorageService {

    private final Path storageLocation;

    public LocalFileStorageService(
            @Value("${ims.storage.insurer-documents-dir}")
            String storageDirectory) {

        this.storageLocation = Paths.get(storageDirectory)
                .toAbsolutePath()
                .normalize();

        try {
            Files.createDirectories(storageLocation);
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Could not initialize document storage", ex
            );
        }
    }

    @Override
    public String store(MultipartFile file, String extension) {

        String documentReference =
                UUID.randomUUID() + "." + extension;

        Path destination = resolveSafePath(documentReference);

        try (InputStream inputStream = file.getInputStream()) {

            Files.copy(inputStream, destination);

            return documentReference;

        } catch (IOException ex) {

            throw new IllegalStateException(
                    "Could not store uploaded document", ex
            );
        }
    }

    @Override
    public Resource loadAsResource(String documentReference) {

        Path filePath = resolveSafePath(documentReference);

        try {

            if (!Files.isRegularFile(filePath)
                    || !Files.isReadable(filePath)) {

                throw new ResourceNotFoundException(
                        "Document file not found"
                );
            }

            Resource resource = new UrlResource(filePath.toUri());

            if (resource.exists() && resource.isReadable()) {
                return resource;
            }

            throw new ResourceNotFoundException(
                    "Document file not found"
            );

        } catch (IOException ex) {

            throw new ResourceNotFoundException(
                    "Unable to access document file"
            );
        }
    }

    @Override
    public void delete(String documentReference) {

        Path filePath = resolveSafePath(documentReference);

        try {
            Files.deleteIfExists(filePath);
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Unable to delete stored document", ex
            );
        }
    }

    private Path resolveSafePath(String documentReference) {

        if (documentReference == null
                || !documentReference.matches(
                    "[a-fA-F0-9-]{36}\\.(pdf|jpg|jpeg|png)")) {

            throw new IllegalArgumentException(
                    "Invalid document reference"
            );
        }

        Path resolved = storageLocation.resolve(documentReference)
                .normalize();

        if (!resolved.startsWith(storageLocation)) {
            throw new IllegalArgumentException(
                    "Invalid storage path"
            );
        }

        return resolved;
    }
}

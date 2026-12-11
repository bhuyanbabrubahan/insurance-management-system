
package com.ims.common.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

    String store(MultipartFile file, String extension);

    Resource loadAsResource(String documentReference);

    void delete(String documentReference);
}

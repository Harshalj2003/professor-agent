package com.professor.agent.service.book;

import com.professor.agent.service.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PdfDownloadService {

    private final WebClient.Builder webClientBuilder;
    private final FileStorageService fileStorageService;

    public record DownloadResult(boolean isSuccess, Path path, String errorMessage) {}

    public DownloadResult download(String url, String title) {
        try {
            String fileName = "book_" + UUID.randomUUID().toString() + ".pdf";
            Path path = fileStorageService.getStorageLocation().resolve(fileName);

            Flux<DataBuffer> dataBufferFlux = webClientBuilder.build()
                    .get()
                    .uri(url)
                    .retrieve()
                    .bodyToFlux(DataBuffer.class);

            DataBufferUtils.write(dataBufferFlux, path, StandardOpenOption.CREATE, StandardOpenOption.WRITE).block();
            
            log.info("Downloaded PDF for '{}' from {} to {}", title, url, path);
            return new DownloadResult(true, path, null);
        } catch (Exception e) {
            log.error("Download failed for {}: {}", title, e.getMessage());
            return new DownloadResult(false, null, e.getMessage());
        }
    }

    /**
     * Legacy method for backward compatibility if needed.
     */
    public String downloadPdf(String url) throws IOException {
        DownloadResult result = download(url, "unknown");
        if (result.isSuccess()) {
            return result.path().getFileName().toString();
        } else {
            throw new IOException(result.errorMessage());
        }
    }
}

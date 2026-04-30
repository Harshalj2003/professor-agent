package com.professor.agent.service.book;

import com.fasterxml.jackson.databind.JsonNode;
import com.professor.agent.model.dto.response.BookResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookDiscoveryService {

    private final RestClient.Builder restClientBuilder;

    public List<BookResult> discover(String subject) {
        CompletableFuture<List<BookResult>> openStaxFuture = CompletableFuture.supplyAsync(() -> searchOpenStax(subject))
                .orTimeout(8, TimeUnit.SECONDS)
                .exceptionally(ex -> new ArrayList<>());

        CompletableFuture<List<BookResult>> googleBooksFuture = CompletableFuture.supplyAsync(() -> searchGoogleBooks(subject))
                .orTimeout(8, TimeUnit.SECONDS)
                .exceptionally(ex -> new ArrayList<>());

        CompletableFuture<List<BookResult>> openLibraryFuture = CompletableFuture.supplyAsync(() -> searchOpenLibrary(subject))
                .orTimeout(8, TimeUnit.SECONDS)
                .exceptionally(ex -> new ArrayList<>());

        List<BookResult> all = new ArrayList<>();
        try { all.addAll(openStaxFuture.join()); } catch (Exception ignored) {}
        try { all.addAll(googleBooksFuture.join()); } catch (Exception ignored) {}
        try { all.addAll(openLibraryFuture.join()); } catch (Exception ignored) {}

        // Smarter filtering: include if ANY word from subject is in title
        String[] keywords = subject.toLowerCase().split("\\s+");
        
        return all.stream()
            .filter(b -> {
                String title = b.getTitle().toLowerCase();
                for (String k : keywords) {
                    if (k.length() > 2 && title.contains(k)) return true;
                }
                return false;
            })
            .collect(Collectors.toMap(b -> b.getTitle().toLowerCase().trim(), b -> b, (e, r) -> e))
            .values().stream()
            .sorted((a, b) -> b.isCurriculumGrade() ? 1 : -1)
            .limit(10)
            .collect(Collectors.toList());
    }

    private List<BookResult> searchGoogleBooks(String subject) {
        try {
            // Broader query: subject + " textbook"
            JsonNode node = restClientBuilder.build()
                    .get()
                    .uri("https://www.googleapis.com/books/v1/volumes?q={q}+textbook&filter=free-ebooks&maxResults=10", subject)
                    .retrieve()
                    .body(JsonNode.class);

            List<BookResult> results = new ArrayList<>();
            JsonNode items = node.path("items");
            if (!items.isArray()) return results;
            
            for (JsonNode item : items) {
                JsonNode vol = item.path("volumeInfo");
                String dl = item.path("accessInfo").path("pdf").path("downloadLink").asText(null);
                if (dl == null) dl = item.path("accessInfo").path("webReaderLink").asText(null);
                
                if (dl != null) {
                    results.add(BookResult.builder()
                            .title(vol.path("title").asText())
                            .authors(vol.path("authors").path(0).asText("Unknown"))
                            .year(2022)
                            .source("Google Books")
                            .downloadUrl(dl)
                            .curriculumGrade(false)
                            .build());
                }
            }
            return results;
        } catch (Exception e) { return new ArrayList<>(); }
    }

    private List<BookResult> searchOpenStax(String subject) {
        try {
            JsonNode node = restClientBuilder.build()
                    .get()
                    .uri("https://openstax.org/api/v2/pages/?type=books.Book&fields=title,high_resolution_pdf_url")
                    .retrieve()
                    .body(JsonNode.class);

            List<BookResult> results = new ArrayList<>();
            for (JsonNode item : node.path("items")) {
                String title = item.path("title").asText("");
                String dl = item.path("high_resolution_pdf_url").asText(null);
                if (dl != null) {
                    results.add(BookResult.builder()
                            .title(title)
                            .source("OpenStax")
                            .downloadUrl(dl)
                            .curriculumGrade(true)
                            .build());
                }
            }
            return results;
        } catch (Exception e) { return new ArrayList<>(); }
    }

    private List<BookResult> searchOpenLibrary(String subject) {
        try {
            JsonNode node = restClientBuilder.build()
                    .get()
                    .uri("https://openlibrary.org/search.json?q={s}&limit=15", subject)
                    .retrieve()
                    .body(JsonNode.class);

            List<BookResult> results = new ArrayList<>();
            for (JsonNode doc : node.path("docs")) {
                if (doc.has("ia")) {
                    String ia = doc.path("ia").path(0).asText();
                    results.add(BookResult.builder()
                            .title(doc.path("title").asText())
                            .authors(doc.path("author_name").path(0).asText("Unknown"))
                            .source("Open Library")
                            .downloadUrl("https://archive.org/download/"+ia+"/"+ia+".pdf")
                            .curriculumGrade(false)
                            .build());
                }
            }
            return results;
        } catch (Exception e) { return new ArrayList<>(); }
    }

    public BookResult findBestBookForSubject(String subject) {
        List<BookResult> r = discover(subject);
        return r.isEmpty() ? null : r.get(0);
    }
}

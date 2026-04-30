package com.professor.agent.service.rag;

import com.professor.agent.model.entity.*;
import com.professor.agent.model.entity.Module;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class MarkdownChunker {

    /**
     * Chunks a parsed Subject hierarchy into Spring AI Documents for vector storage.
     */
    public List<Document> chunk(Subject subject) {
        List<Document> documents = new ArrayList<>();

        for (Module module : subject.getModules()) {
            for (Chapter chapter : module.getChapters()) {
                for (Topic topic : chapter.getTopics()) {
                    String contextHeader = String.format("[Module: %s > Chapter: %s > Topic: %s]\n\n",
                            module.getTitle(), chapter.getTitle(), topic.getTitle());
                    
                    String content = contextHeader + topic.getContent();
                    
                    Document doc = new Document(content, Map.of(
                            "subject_id", subject.getId().toString(),
                            "curriculum_id", subject.getId().toString(),
                            "module_id", module.getId().toString(),
                            "chapter_id", chapter.getId().toString(),
                            "topic_id", topic.getId().toString(),
                            "topic_internal_id", topic.getTopicId() != null ? topic.getTopicId() : "N/A",
                            "source_type", "md_curriculum",
                            "source_id", subject.getId().toString()
                    ));
                    
                    documents.add(doc);
                }
            }
        }

        return documents;
    }
}

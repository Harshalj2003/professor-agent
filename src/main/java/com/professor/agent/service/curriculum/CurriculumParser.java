package com.professor.agent.service.curriculum;

import com.professor.agent.model.entity.*;
import com.professor.agent.model.entity.Module;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class CurriculumParser {

    public Subject parse(String content, String subjectName) {
        Subject subject = Subject.builder()
                .name(subjectName)
                .build();

        // Extract Frontmatter
        Pattern frontmatterPattern = Pattern.compile("^---\\s*\\n(.*?)\\n---\\s*\\n", Pattern.DOTALL);
        Matcher frontmatterMatcher = frontmatterPattern.matcher(content);
        String body = content;
        if (frontmatterMatcher.find()) {
            String frontmatter = frontmatterMatcher.group(1);
            subject.setAuthor(extractValue(frontmatter, "author"));
            if (subject.getName() == null || subject.getName().isEmpty()) {
                subject.setName(extractValue(frontmatter, "subject"));
            }
            body = content.substring(frontmatterMatcher.end());
        }

        // Split by Modules - Use a more robust split
        String[] moduleSections = body.split("(?m)^# Module\\s+");
        int moduleOrder = 1;

        for (int i = 0; i < moduleSections.length; i++) {
            String moduleContent = moduleSections[i].trim();
            if (moduleContent.isEmpty()) continue;
            
            com.professor.agent.model.entity.Module module = parseModule(moduleContent, subject, moduleOrder++);
            subject.getModules().add(module);
        }

        return subject;
    }

    private Module parseModule(String content, Subject subject, int order) {
        String[] lines = content.split("\\n");
        String title = lines[0].trim();
        
        Module module = Module.builder()
                .subject(subject)
                .title("Module " + title)
                .sequenceOrder(order)
                .build();

        module.setDescription(extractMetadata(content, "description"));

        String[] chapterSections = content.split("(?m)^## Chapter\\s+");
        for (int i = 1; i < chapterSections.length; i++) {
            Chapter chapter = parseChapter(chapterSections[i], module, i);
            module.getChapters().add(chapter);
        }

        return module;
    }

    private Chapter parseChapter(String content, Module module, int order) {
        String[] lines = content.split("\\n");
        String title = lines[0].trim();

        Chapter chapter = Chapter.builder()
                .module(module)
                .title("Chapter " + title)
                .sequenceOrder(order)
                .build();

        String[] topicSections = content.split("(?m)^### Topic:\\s+");
        for (int i = 1; i < topicSections.length; i++) {
            Topic topic = parseTopic(topicSections[i], chapter, i);
            chapter.getTopics().add(topic);
        }
        return chapter;
    }

    private Topic parseTopic(String content, Chapter chapter, int order) {
        String[] lines = content.split("\\n");
        String title = lines[0].trim();

        Topic topic = Topic.builder()
                .chapter(chapter)
                .title(title)
                .sequenceOrder(order)
                .topicId(extractMetadata(content, "topic_id"))
                .difficulty(extractMetadata(content, "difficulty"))
                .keywords(extractMetadata(content, "keywords"))
                .prerequisites(extractMetadata(content, "prerequisites"))
                .build();

        StringBuilder topicContent = new StringBuilder();
        boolean metadataDone = false;
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.startsWith(">") && !metadataDone) {
                continue;
            }
            if (line.startsWith("[ASSESSMENT]")) {
                break;
            }
            metadataDone = true;
            topicContent.append(lines[i]).append("\n");
        }
        topic.setContent(topicContent.toString().trim());

        if (content.contains("[ASSESSMENT]")) {
            parseAssessment(content, topic);
        }
        return topic;
    }

    private void parseAssessment(String content, Topic topic) {
        Pattern assessmentPattern = Pattern.compile("\\[ASSESSMENT\\](.*?)(?=###|##|#|$)", Pattern.DOTALL);
        Matcher matcher = assessmentPattern.matcher(content);
        if (matcher.find()) {
            String block = matcher.group(1);
            TopicAssessment assessment = TopicAssessment.builder()
                    .topic(topic)
                    .questionType(extractMetadata(block, "type"))
                    .questionText(extractMetadata(block, "question"))
                    .options(extractMetadata(block, "options"))
                    .correctAnswer(extractMetadata(block, "answer"))
                    .explanation(extractMetadata(block, "explanation"))
                    .build();
            topic.getAssessments().add(assessment);
        }
    }

    private String extractValue(String block, String key) {
        Pattern pattern = Pattern.compile("^" + key + ":\\s*(.*)$", Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(block);
        return matcher.find() ? matcher.group(1).trim() : null;
    }

    private String extractMetadata(String block, String key) {
        Pattern pattern = Pattern.compile("^>\\s*" + key + ":\\s*(.*)$", Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(block);
        return matcher.find() ? matcher.group(1).trim() : null;
    }
}

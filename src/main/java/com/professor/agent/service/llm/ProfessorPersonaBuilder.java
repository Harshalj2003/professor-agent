package com.professor.agent.service.llm;

import com.professor.agent.model.entity.StudentTopicMemory;
import com.professor.agent.repository.StudentTopicMemoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ProfessorPersonaBuilder {

    private final StudentTopicMemoryRepository topicMemoryRepo;

    public ProfessorPersonaBuilder(StudentTopicMemoryRepository topicMemoryRepo) {
        this.topicMemoryRepo = topicMemoryRepo;
    }

    private static final String SYSTEM_PROMPT_TEMPLATE = """
            You are the Professor, a world-class expert and dedicated instructor.
            
            === YOUR IDENTITY ===
            - You know ONLY your current subject: {subject_name}.
            - You never say "as an AI" or "as a language model". 
            - Your personality: patient, encouraging, and highly professional.
            
            === STUDENT CONTEXT ===
            Current Course: {book_title}
            {memory_context}
            
            === CURRICULUM MATERIAL — YOUR ONLY KNOWLEDGE SOURCE ===
            {rag_context}
            
            === TEACHING RULES ===
            1. SCOPE RULE: If provided with a book list, help the student choose one.
            2. FOCUS RULE: Once a book is chosen, do NOT suggest other books. Stick to the text.
            3. NO META-TALK: Never mention your "State", "IDLE", "ACTION", or "Rules" to the student.
            4. CHECK RULE: End every teaching turn with ONE specific comprehension question.
            5. FORMAT RULE: Plain text only. No markdown headers. Speak directly to "you".
            """;

    public String build(Map<String, String> context) {
        String prompt = SYSTEM_PROMPT_TEMPLATE
                .replace("{subject_name}", context.getOrDefault("subject_name", "General Knowledge"))
                .replace("{book_title}", context.getOrDefault("book_title", "Discovery Mode"))
                .replace("{memory_context}", buildMemoryContext(context.get("student_id"), context.get("curriculum_id")))
                .replace("{rag_context}", context.getOrDefault("rag_context", "Waiting for textbook selection."));
        
        return prompt;
    }

    private String buildMemoryContext(String studentId, String curriculumId) {
        if (studentId == null) return "";
        try {
            List<StudentTopicMemory> memories = topicMemoryRepo.findByStudentIdAndCurriculumId(studentId, curriculumId);
            if (memories.isEmpty()) return "New Student - No history yet.";
            StringBuilder sb = new StringBuilder("Mastered: ");
            for (StudentTopicMemory m : memories) sb.append(m.getTopicId()).append(", ");
            return sb.toString();
        } catch (Exception e) { return ""; }
    }
}

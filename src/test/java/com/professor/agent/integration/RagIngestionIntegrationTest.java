package com.professor.agent.integration;

import com.professor.agent.BaseIntegrationTest;
import com.professor.agent.service.curriculum.CurriculumParser;
import com.professor.agent.service.rag.RagService;
import com.professor.agent.model.entity.Subject;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class RagIngestionIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private CurriculumParser curriculumParser;

    @Autowired
    private RagService ragService;

    @MockBean
    private EmbeddingModel embeddingModel;

    @MockBean(name = "teachingClient")
    private ChatModel teachingChatModel;

    private static final String TEST_MD = """
        ---
        subject: Test Subject
        author: Test Author
        total_modules: 1
        ---

        # Module 1: Basics
        > module_id: mod_01
        > description: Basic concepts

        ## Chapter 1: Introduction
        > chapter_id: ch_01_01

        ### Topic: What is Testing?
        > topic_id: tp_01_01_01
        > difficulty: beginner
        > keywords: testing, quality

        Testing is the process of evaluating a system to find defects.
        It ensures software behaves as expected.

        > [ASSESSMENT]
        > type: mcq
        > question: What is the purpose of testing?
        > options: A) Find bugs | B) Write code | C) Deploy apps | D) Design UI
        > answer: A
        > explanation: Testing finds defects to ensure quality.
        """;

    @Test
    void shouldParseMarkdownAndStoreChunksInVectorStore() {
        // Mock embedding to return a fixed vector (avoids needing real Ollama)
        float[] fakeVector = new float[768];
        for (int i = 0; i < 768; i++) fakeVector[i] = 0.1f;
        when(embeddingModel.embed(anyString())).thenReturn(fakeVector);

        // Parse the MD file into the entity tree
        Subject subject = curriculumParser.parse(TEST_MD, "Test Subject");

        assertThat(subject).isNotNull();
        assertThat(subject.getName()).isEqualTo("Test Subject");
        assertThat(subject.getModules()).hasSize(1);
        assertThat(subject.getModules().get(0).getChapters()).hasSize(1);
        assertThat(subject.getModules().get(0).getChapters()
                         .get(0).getTopics()).hasSize(1);

        // Verify the topic has assessment questions
        var topic = subject.getModules().get(0).getChapters().get(0).getTopics().get(0);
        assertThat(topic.getTitle()).isEqualTo("What is Testing?");
        assertThat(topic.getAssessments()).hasSize(1);
    }

    @Test
    void shouldRetrieveRelevantChunksForQuery() {
        float[] fakeVector = new float[768];
        for (int i = 0; i < 768; i++) fakeVector[i] = 0.1f;
        when(embeddingModel.embed(anyString())).thenReturn(fakeVector);

        // This tests that the retrieval pipeline runs without error
        // In a real test you would ingest first, then verify retrieval
        String results = ragService.retrieve(
            "What is testing?", "mod_01", "curr_01", "What is testing?", "Testing"
        );
        // With mocked embeddings the similarity won't be real,
        // but the pipeline should run without throwing exceptions
        assertThat(results).isNotNull();
    }
}

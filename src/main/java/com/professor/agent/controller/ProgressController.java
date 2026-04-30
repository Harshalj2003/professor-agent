package com.professor.agent.controller;

import com.professor.agent.model.dto.response.ProgressReport;
import com.professor.agent.model.entity.StudentSession;
import com.professor.agent.repository.StudentSessionRepository;
import com.professor.agent.service.student.StudentModelService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/progress")
@RequiredArgsConstructor
public class ProgressController {

    private final StudentModelService studentModelService;
    private final StudentSessionRepository sessionRepository;

    @GetMapping("/{studentId}/{curriculumId}")
    public ResponseEntity<ProgressReport> getProgress(@PathVariable String studentId, @PathVariable String curriculumId) {
        ProgressReport report = studentModelService.getProgressReport(studentId, curriculumId);
        return ResponseEntity.ok(report);
    }

    @GetMapping("/{studentId}/active")
    public ResponseEntity<List<StudentSession>> getActiveSessions(@PathVariable UUID studentId) {
        return ResponseEntity.ok(sessionRepository.findByStudentId(studentId));
    }
}

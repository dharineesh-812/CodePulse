package com.codepulse.core.question.controller;

import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.question.dto.DailyQuestionDto;
import com.codepulse.core.question.dto.DailyQuestionsResponseDto;
import com.codepulse.core.question.service.DailyQuestionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/questions/daily")
public class DailyQuestionController {

    private final DailyQuestionService dailyQuestionService;

    public DailyQuestionController(DailyQuestionService dailyQuestionService) {
        this.dailyQuestionService = dailyQuestionService;
    }

    @GetMapping
    public ResponseEntity<DailyQuestionsResponseDto> getAllDaily() {
        return ResponseEntity.ok(dailyQuestionService.getAllDailyQuestions());
    }

    @GetMapping("/leetcode")
    public ResponseEntity<DailyQuestionDto> getLeetCodeDaily() {
        return ResponseEntity.ok(dailyQuestionService.getDailyQuestion(QuestionPlatform.LEETCODE));
    }

    @GetMapping("/geeksforgeeks")
    public ResponseEntity<DailyQuestionDto> getGeeksForGeeksDaily() {
        return ResponseEntity.ok(dailyQuestionService.getDailyQuestion(QuestionPlatform.GEEKSFORGEEKS));
    }
}

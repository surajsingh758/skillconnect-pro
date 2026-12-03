package com.skillconnect.enrollment.controller;

import com.skillconnect.enrollment.dto.ChatMessageRequest;
import com.skillconnect.enrollment.dto.ChatMessageResponse;
import com.skillconnect.enrollment.dto.ChatThreadResponse;
import com.skillconnect.enrollment.security.AuthUser;
import com.skillconnect.enrollment.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService service;

    public ChatController(ChatService service) {
        this.service = service;
    }

    // Conversation list with last message and unread count (student: my courses, instructor: my students)
    @GetMapping("/threads")
    public List<ChatThreadResponse> threads(@AuthenticationPrincipal AuthUser user) {
        return service.threads(user);
    }

    // For the badge in the navbar
    @GetMapping("/unread-count")
    public Map<String, Long> unread(@AuthenticationPrincipal AuthUser user) {
        return Map.of("unread", service.unreadTotal(user));
    }

    // Student: GET /api/chat/courses/5/messages?afterId=0
    // Instructor: GET /api/chat/courses/5/messages?studentId=12&afterId=0
    @GetMapping("/courses/{courseId}/messages")
    public List<ChatMessageResponse> messages(@AuthenticationPrincipal AuthUser user, @PathVariable Long courseId,
                                              @RequestParam(required = false) Long studentId,
                                              @RequestParam(required = false) Long afterId) {
        return service.open(user, courseId, studentId, afterId);
    }

    @PostMapping("/messages")
    public ResponseEntity<ChatMessageResponse> send(@AuthenticationPrincipal AuthUser user,
                                                    @Valid @RequestBody ChatMessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.send(user, request));
    }
}

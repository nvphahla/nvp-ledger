/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.controller;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.NotificationInboxResponse;
import com.nvp.ledger.dto.NotificationResponse;
import com.nvp.ledger.exception.ResourceNotFoundException;
import com.nvp.ledger.model.User;
import com.nvp.ledger.repository.UserRepository;
import com.nvp.ledger.service.NotificationService;
import java.util.Locale;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Inbox routes resolve ownership exclusively from the authenticated session principal
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
   private final NotificationService notificationService;
   private final UserRepository userRepository;

   public NotificationController(
            NotificationService notificationService,
            UserRepository userRepository) {
        this.notificationService = notificationService;
        this.userRepository = userRepository;
   }

  @GetMapping
   public ResponseEntity<NotificationInboxResponse> getInbox(
            Authentication authentication) {
        return ResponseEntity.ok(notificationService.getInbox(currentUser(authentication).getId()));
    }

    @PatchMapping("/{notificationId}/read")
   public ResponseEntity<NotificationResponse> markRead(
            @PathVariable Long notificationId,
            Authentication authentication) {
       return ResponseEntity.ok(notificationService.markRead(notificationId, currentUser(authentication).getId()));
    }

   @PatchMapping("/read-all")
   public ResponseEntity<Integer> markAllRead(
            Authentication authentication) {
        return ResponseEntity.ok(notificationService.markAllRead(currentUser(authentication).getId()));
   }

   private User currentUser(Authentication authentication) {
       String email = authentication.getName().trim().toLowerCase(Locale.ROOT);
       return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
   }
}

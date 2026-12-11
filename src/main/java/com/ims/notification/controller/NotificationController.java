package com.ims.notification.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.data.web.PageableDefault;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import com.ims.common.response.ApiResponse;
import com.ims.common.security.ResourceOwnershipGuard;

import com.ims.notification.dto.NotificationResponse;
import com.ims.notification.service.NotificationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'INSURER')")
public class NotificationController {

    private final NotificationService notificationService;

    private final ResourceOwnershipGuard ownershipGuard;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> history(

        @RequestParam(required = false)
        Long insurerId,

        @PageableDefault(
            size = 20,
            sort = "createdAt",
            direction = Sort.Direction.DESC
        )
        Pageable pageable

    ) {

        Long effectiveInsurerId;

        if (ownershipGuard.isSuperAdmin()) {

            effectiveInsurerId = insurerId;

        } else {

            Long loggedInInsurerId =
                ownershipGuard.currentInsurerId();

            if (insurerId != null
                    && !insurerId.equals(loggedInInsurerId)) {

                throw new org.springframework.security.access.AccessDeniedException(
                    "You cannot access another insurer's notifications"
                );
            }

            effectiveInsurerId = loggedInInsurerId;
        }

        Page<NotificationResponse> response =
            notificationService.getHistory(
                effectiveInsurerId,
                pageable
            ).map(NotificationResponse::from);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Notification history fetched successfully",
                response
            )
        );
    }
}
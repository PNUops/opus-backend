package com.opus.opus.modules.invitation.api;

import com.opus.opus.global.security.annotation.LoginMember;
import com.opus.opus.modules.invitation.application.InvitationCommandService;
import com.opus.opus.modules.invitation.application.InvitationQueryService;
import com.opus.opus.modules.invitation.application.dto.request.AdminInvitationSearchRequest;
import com.opus.opus.modules.invitation.application.dto.request.InvitationCreateRequest;
import com.opus.opus.modules.invitation.application.dto.response.AdminInvitationResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationAssignmentResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationCreateResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationHistoryResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationResponse;
import com.opus.opus.modules.invitation.application.dto.response.InvitationSummaryResponse;
import com.opus.opus.modules.member.application.dto.response.SignInResponse;
import com.opus.opus.modules.member.domain.Member;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
public class InvitationController {

    private final InvitationCommandService invitationCommandService;
    private final InvitationQueryService invitationQueryService;

    @Secured("ROLE_관리자")
    @PostMapping("/admin/invitations")
    public ResponseEntity<InvitationCreateResponse> createInvitation(@LoginMember final Member admin,
                                                                     @Valid @RequestBody final InvitationCreateRequest request) {
        final InvitationCreateResponse response = invitationCommandService.createInvitation(admin.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Secured("ROLE_관리자")
    @PostMapping("/admin/invitations/{invitationId}/reissue")
    public ResponseEntity<InvitationCreateResponse> reissueInvitation(@LoginMember final Member admin,
                                                                      @PathVariable final Long invitationId) {
        final InvitationCreateResponse response = invitationCommandService.reissueInvitation(admin.getId(),
                invitationId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Secured("ROLE_관리자")
    @PatchMapping("/admin/invitations/{invitationId}/cancel")
    public ResponseEntity<Void> cancelInvitation(@LoginMember final Member admin,
                                                 @PathVariable final Long invitationId) {
        invitationCommandService.cancelInvitation(admin.getId(), invitationId);
        return ResponseEntity.noContent().build();
    }

    @Secured("ROLE_관리자")
    @GetMapping("/admin/invitations")
    public ResponseEntity<Page<AdminInvitationResponse>> getAdminInvitations(
            @Valid @ModelAttribute final AdminInvitationSearchRequest request) {
        return ResponseEntity.ok(invitationQueryService.getAdminInvitations(request.keyword(), request.status(),
                request.contestId(), request.page(), request.size()));
    }

    @Secured("ROLE_관리자")
    @GetMapping("/admin/invitations/summary")
    public ResponseEntity<InvitationSummaryResponse> getInvitationSummary(
            @RequestParam(required = false) final Long contestId) {
        return ResponseEntity.ok(invitationQueryService.getInvitationSummary(contestId));
    }

    @Secured("ROLE_관리자")
    @GetMapping("/admin/invitations/{invitationId}/histories")
    public ResponseEntity<List<InvitationHistoryResponse>> getInvitationHistories(
            @PathVariable final Long invitationId) {
        return ResponseEntity.ok(invitationQueryService.getInvitationHistories(invitationId));
    }

    @Secured("ROLE_관리자")
    @GetMapping("/admin/invitations/{invitationId}/assignment")
    public ResponseEntity<InvitationAssignmentResponse> getInvitationAssignment(
            @PathVariable final Long invitationId) {
        return ResponseEntity.ok(invitationQueryService.getInvitationAssignment(invitationId));
    }

    @GetMapping("/invitations/{token}")
    public ResponseEntity<InvitationResponse> getInvitation(@PathVariable final String token) {
        return ResponseEntity.ok(invitationQueryService.getInvitation(token));
    }

    @PostMapping("/invitations/{token}/accept")
    public ResponseEntity<SignInResponse> acceptInvitation(@LoginMember final Member member,
                                                           @PathVariable final String token) {
        return ResponseEntity.ok(invitationCommandService.acceptInvitation(member.getId(), token));
    }
}

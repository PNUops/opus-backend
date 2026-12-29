package com.opus.opus.modules.member.application;

import static com.opus.opus.modules.file.domain.FileImageType.PROFILE;
import static com.opus.opus.modules.file.domain.ReferenceDomainType.MEMBER;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_관리자;
import static com.opus.opus.modules.member.domain.MemberRoleType.ROLE_학생;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ADMIN_ROLE_NOT_BASE_ROLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ADMIN_PERMISSION_UNCHANGED;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ALREADY_WITHDRAWN_MEMBER;
import static com.opus.opus.modules.member.exception.MemberExceptionType.BASE_ROLE_REQUIRED;
import static com.opus.opus.modules.member.exception.MemberExceptionType.BASE_ROLES_REQUIRED;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_CHANGE_OWN_ADMIN_PERMISSION;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_CHANGE_OWN_ROLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_CHANGE_SAME_PASSWORD;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_MATCH_EMAIL_AUTH_CODE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_MATCH_PASSWORD;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_UPDATE_STUDENT_ID;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_VERIFY_EXPIRED_EMAIL_AUTH_CODE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.CANNOT_WITHDRAW_SELF;
import static com.opus.opus.modules.member.exception.MemberExceptionType.EMAIL_AUTH_LIMIT_EXCEEDED;
import static com.opus.opus.modules.member.exception.MemberExceptionType.EMAIL_AUTH_MAIL_BUSY;
import static com.opus.opus.modules.member.exception.MemberExceptionType.FAKE_MEMBER_ADMIN_PERMISSION_NOT_MANAGEABLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.FAKE_MEMBER_NOT_MANAGEABLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.INVALID_EMAIL_OR_PASSWORD;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_ADMIN;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_FOUND_MEMBER;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_FOUND_STAFF_INFO;
import static com.opus.opus.modules.member.exception.MemberExceptionType.NOT_VERIFIED_EMAIL_AUTH;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ROLE_CHANGE_BLOCKED_BY_ASSIGNMENT;
import static com.opus.opus.modules.member.exception.MemberExceptionType.ROLE_CHANGE_CONFLICT;
import static com.opus.opus.modules.member.exception.MemberExceptionType.SAME_ROLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.SOCIAL_MEMBER_CANNOT_USE_GENERAL_LOGIN;
import static com.opus.opus.modules.member.exception.MemberExceptionType.WITHDRAWN_MEMBER_ADMIN_PERMISSION_NOT_MODIFIABLE;
import static com.opus.opus.modules.member.exception.MemberExceptionType.WITHDRAWN_MEMBER_NOT_MODIFIABLE;

import com.opus.opus.global.security.JwtProvider;
import com.opus.opus.global.util.AuthRedisUtil;
import com.opus.opus.global.util.GoogleTokenManager;
import com.opus.opus.modules.contest.application.convenience.ContestMemberConvenience;
import com.opus.opus.modules.file.application.FileImageCommandService;
import com.opus.opus.modules.member.application.convenience.MemberConvenience;
import com.opus.opus.modules.member.application.convenience.RoleChangeBlockerConvenience;
import com.opus.opus.modules.member.application.dto.request.AdminPermissionChangeRequest;
import com.opus.opus.modules.member.application.dto.request.EmailAuthConfirmRequest;
import com.opus.opus.modules.member.application.dto.request.EmailAuthRequest;
import com.opus.opus.modules.member.application.dto.request.ForceDeleteMemberRequest;
import com.opus.opus.modules.member.application.dto.request.GithubUrlUpdateRequest;
import com.opus.opus.modules.member.application.dto.request.MemberRolesChangeRequest;
import com.opus.opus.modules.member.application.dto.request.PasswordUpdateMyPageRequest;
import com.opus.opus.modules.member.application.dto.request.PasswordUpdateRequest;
import com.opus.opus.modules.member.application.dto.request.ProfileVisibilityUpdateRequest;
import com.opus.opus.modules.member.application.dto.request.SignInRequest;
import com.opus.opus.modules.member.application.dto.request.SignUpRequest;
import com.opus.opus.modules.member.application.dto.request.StudentIdUpdateRequest;
import com.opus.opus.modules.member.application.dto.response.RoleChangeBlockersResponse;
import com.opus.opus.modules.member.application.dto.response.RoleChangeBlockersResponse.StaffAssignment;
import com.opus.opus.modules.member.application.dto.response.RoleChangeBlockersResponse.TeamMembership;
import com.opus.opus.modules.member.application.dto.response.SignInResponse;
import com.opus.opus.modules.member.domain.AdminActivityHistory;
import com.opus.opus.modules.member.domain.AdminActivityType;
import com.opus.opus.modules.member.domain.Member;
import com.opus.opus.modules.member.domain.MemberRoleType;
import com.opus.opus.modules.member.domain.MemberWithdrawalHistory;
import com.opus.opus.modules.member.domain.MemberWithdrawalReason;
import com.opus.opus.modules.member.domain.StaffInfo;
import com.opus.opus.modules.member.domain.dao.AdminActivityHistoryRepository;
import com.opus.opus.modules.member.domain.dao.MemberRepository;
import com.opus.opus.modules.member.domain.dao.MemberWithdrawalHistoryRepository;
import com.opus.opus.modules.member.domain.dao.StaffInfoRepository;
import com.opus.opus.modules.member.exception.MemberException;
import com.opus.opus.modules.member.exception.MemberExceptionType;
import com.opus.opus.modules.team.application.convenience.TeamMemberConvenience;
import java.security.SecureRandom;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;


@Service
@Transactional
@RequiredArgsConstructor
public class MemberCommandService {

    private final MemberRepository memberRepository;
    private final StaffInfoRepository staffInfoRepository;
    private final MemberWithdrawalHistoryRepository memberWithdrawalHistoryRepository;
    private final AdminActivityHistoryRepository adminActivityHistoryRepository;

    private final MemberConvenience memberConvenience;
    private final RoleChangeBlockerConvenience roleChangeBlockerConvenience;
    private final TeamMemberConvenience teamMemberConvenience;
    private final ContestMemberConvenience contestMemberConvenience;

    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final EmailAuthMailSender emailAuthMailSender;
    private final AuthRedisUtil authRedisUtil;
    private final GoogleTokenManager googleTokenManager;
    private final FileImageCommandService fileImageCommandService;


    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int AUTH_CODE_LENGTH = 10;
    private static final char[] AUTH_CODE_POOL = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789".toCharArray();

    private static final long SIGNUP_VERIFIED_TTL = 10L;
    private static final String SIGNUP_EMAIL_AUTH_KEY_PREFIX = "signup:email:auth:";
    private static final String SIGNUP_EMAIL_VERIFIED_KEY_PREFIX = "signup:email:verified:";

    private static final long SIGNIN_VERIFIED_TTL = 10L;
    private static final String SIGNIN_EMAIL_AUTH_KEY_PREFIX = "signin:email:auth:";
    private static final String SIGNIN_EMAIL_VERIFIED_KEY_PREFIX = "signin:email:verified:";

    private static final int MAX_AUTH_ATTEMPTS = 5;
    private static final long AUTH_ATTEMPT_TTL = 1L;
    private static final String EMAIL_AUTH_COUNT_KEY_PREFIX = "email:auth:count:";

    private static final String VERIFIED_VALUE = "true";

    private static final String STAFF_MEMBER_TYPE = "STAFF";

    private static final String ROLE_PREFIX = "ROLE_";
    private static final String NO_ROLE = "없음";

    public void signUp(final SignUpRequest request) {
        final String email = request.email();
        verifyVerifiedKey(signUpVerifiedKey(email));

        final String encodingPassword = passwordEncoder.encode(request.password());

        if (isStaffSignUp(request.memberType())) {
            signUpStaff(request, encodingPassword);
        } else {
            signUpStudent(request, encodingPassword);
        }

        authRedisUtil.delete(signUpVerifiedKey(email));
    }

    public void signUpEmailAuth(final EmailAuthRequest request) {
        final String email = request.email();
        memberConvenience.validatePusanDomain(email);
        checkEmailAuthLimit(email);

        sendAuthCodeMail(email, signUpAuthKey(email));
    }

    public void confirmSignUpEmailAuth(final EmailAuthConfirmRequest request) {
        final String email = request.email();
        validateSignUpAuthCode(email, request.authCode());

        authRedisUtil.delete(signUpAuthKey(email));
        authRedisUtil.set(signUpVerifiedKey(email), VERIFIED_VALUE, SIGNUP_VERIFIED_TTL, TimeUnit.MINUTES);
    }

    public SignInResponse signIn(final SignInRequest request) {
        final Member member = memberConvenience.findByEmail(request.email())
                .orElseThrow(() -> new MemberException(INVALID_EMAIL_OR_PASSWORD));
        checkGeneralMember(member);
        checkSignInPassword(member.getPassword(), request.password());

        final List<String> roles = member.getRoles().stream()
                .map(MemberRoleType::toString)
                .toList();

        final String token = jwtProvider.createToken(String.valueOf(member.getId()), roles, member.getName());
        return SignInResponse.from(member, token);
    }

    public void signInEmailAuth(final EmailAuthRequest request) {
        final String email = request.email();
        checkEmailAuthLimit(email);

        final Member member = memberConvenience.getValidateExistMemberByEmail(email);
        checkGeneralMember(member);

        sendAuthCodeMail(email, signInAuthKey(email));
    }

    public void confirmSignInEmailAuth(final EmailAuthConfirmRequest request) {
        final String email = request.email();
        final Member member = memberConvenience.getValidateExistMemberByEmail(email);
        checkGeneralMember(member);

        validateSignInAuthCode(email, request.authCode());

        authRedisUtil.delete(signInAuthKey(email));
        authRedisUtil.set(signInVerifiedKey(email), VERIFIED_VALUE, SIGNIN_VERIFIED_TTL, TimeUnit.MINUTES);
    }

    public void updatePassword(final PasswordUpdateRequest request) {
        final String email = request.email();
        final Member member = memberConvenience.getValidateExistMemberByEmail(email);
        checkGeneralMember(member);

        verifyVerifiedKey(signInVerifiedKey(email));

        checkEqualPassword(request.newPassword(), member);
        member.updatePassword(passwordEncoder.encode(request.newPassword()));

        authRedisUtil.delete(signInVerifiedKey(email));
    }

    public void updatePasswordInMyPage(final Member member, final PasswordUpdateMyPageRequest request) {
        checkCorrectPassword(member.getPassword(), request.password());
        checkEqualPassword(request.newPassword(), member);
        member.updatePassword(passwordEncoder.encode(request.newPassword()));
    }

    private void verifyVerifiedKey(final String verifiedKey) {
        if (authRedisUtil.get(verifiedKey) == null) {
            throw new MemberException(NOT_VERIFIED_EMAIL_AUTH);
        }
    }

    private boolean isStaffSignUp(final String memberType) {
        return STAFF_MEMBER_TYPE.equals(memberType);
    }

    private void signUpStudent(final SignUpRequest request, final String encodingPassword) {
        final String email = request.email();

        // 가짜 회원 여부 먼저 확인
        final Optional<Member> fakeMember = memberRepository.findByEmail(email)
                .filter(Member::isFakeMember);

        if (fakeMember.isPresent()) { // 가짜 회원이 등록되어있는 경우 일반 회원으로 전환
            fakeMember.get().convertFakeToGeneral(email, encodingPassword, request.studentId());
        } else {
            memberConvenience.checkIsDuplicateEmail(email);
            memberRepository.findByStudentIdAndName(request.studentId(), request.name())
                    .ifPresentOrElse(
                            member -> member.updateTeamLeaderInfo(email, encodingPassword),
                            () -> registerNewMember(request.name(), request.studentId(), email, encodingPassword)
                    );
        }
    }

    private void signUpStaff(final SignUpRequest request, final String encodingPassword) {
        final StaffInfo staffInfo = staffInfoRepository.findByEmailAndName(request.email(), request.name())
                .orElseThrow(() -> new MemberException(NOT_FOUND_STAFF_INFO));

        final MemberRoleType role = staffInfo.getRole();
        validateStaffRole(role);

        memberConvenience.checkIsDuplicateEmail(request.email());
        memberConvenience.checkIsDuplicateStudentId(request.studentId());

        memberRepository.save(Member.generalMember()
                .name(request.name())
                .studentId(request.studentId())
                .email(request.email())
                .password(encodingPassword)
                .roles(Set.of(role))
                .build());
    }

    private void validateStaffRole(final MemberRoleType role) {
        if (role != MemberRoleType.ROLE_교수 && role != MemberRoleType.ROLE_직원) {
            throw new MemberException(NOT_FOUND_STAFF_INFO);
        }
    }

    private void registerNewMember(final String name, final String studentId, final String email,
                                   final String password) {
        memberConvenience.checkIsDuplicateStudentId(studentId);

        memberRepository.save(Member.generalMember()
                .name(name)
                .studentId(studentId)
                .email(email)
                .password(password)
                .roles(Set.of(ROLE_학생))
                .build());
    }

    private static String generateRandomAuthCode() {
        final char[] buf = new char[AUTH_CODE_LENGTH];
        for (int i = 0; i < buf.length; i++) {
            buf[i] = AUTH_CODE_POOL[SECURE_RANDOM.nextInt(AUTH_CODE_POOL.length)];
        }
        return new String(buf);
    }

    private void sendAuthCodeMail(final String email, final String authKey) {
        final String countKey = emailAuthCountKey(email);
        try {
            emailAuthMailSender.send(email, generateRandomAuthCode(), authKey, countKey, System.currentTimeMillis());
        } catch (final TaskRejectedException e) {
            authRedisUtil.decrementIfExists(countKey);
            throw new MemberException(EMAIL_AUTH_MAIL_BUSY);
        }
    }

    private void validateAuthCode(final String authKey, final String inputCode) {
        Optional.ofNullable(authRedisUtil.get(authKey))
                .map(code -> {
                    if (!code.equals(inputCode)) {
                        throw new MemberException(CANNOT_MATCH_EMAIL_AUTH_CODE);
                    }
                    return code;
                })
                .orElseThrow(() -> new MemberException(CANNOT_VERIFY_EXPIRED_EMAIL_AUTH_CODE));
    }

    private void validateSignUpAuthCode(final String email, final String inputCode) {
        validateAuthCode(signUpAuthKey(email), inputCode);
    }

    private void validateSignInAuthCode(final String email, final String inputCode) {
        validateAuthCode(signInAuthKey(email), inputCode);
    }

    private void checkCorrectPassword(final String savePassword, final String inputPassword) {
        if (!passwordEncoder.matches(inputPassword, savePassword)) {
            throw new MemberException(CANNOT_MATCH_PASSWORD);
        }
    }

    private void checkSignInPassword(final String savePassword, final String inputPassword) {
        if (!passwordEncoder.matches(inputPassword, savePassword)) {
            throw new MemberException(INVALID_EMAIL_OR_PASSWORD);
        }
    }

    private void checkEqualPassword(final String newPassword, final Member member) {
        if (passwordEncoder.matches(newPassword, member.getPassword())) {
            throw new MemberException(CANNOT_CHANGE_SAME_PASSWORD);
        }
    }

    private void checkGeneralMember(final Member member) {
        if (member.isSocialMember()) {
            throw new MemberException(SOCIAL_MEMBER_CANNOT_USE_GENERAL_LOGIN);
        }
    }

    private static String signUpAuthKey(final String email) {
        return SIGNUP_EMAIL_AUTH_KEY_PREFIX + email;
    }

    private static String signUpVerifiedKey(final String email) {
        return SIGNUP_EMAIL_VERIFIED_KEY_PREFIX + email;
    }

    private static String signInAuthKey(final String email) {
        return SIGNIN_EMAIL_AUTH_KEY_PREFIX + email;
    }

    private static String signInVerifiedKey(final String email) {
        return SIGNIN_EMAIL_VERIFIED_KEY_PREFIX + email;
    }

    private static String emailAuthCountKey(final String email) {
        return EMAIL_AUTH_COUNT_KEY_PREFIX + email;
    }

    public void updateStudentId(final Long memberId, final StudentIdUpdateRequest request) {
        final Member member = memberConvenience.getValidateExistMember(memberId);

        validateStudentIdUpdatable(member);
        memberConvenience.checkIsDuplicateStudentId(request.studentId());

        member.updateStudentId(request.studentId());
    }

    public void withdraw(final Member member) {
        validateNotAdminWithdrawal(member);

        memberWithdrawalHistoryRepository.save(
                MemberWithdrawalHistory.builder()
                        .memberId(member.getId())
                        .reason(MemberWithdrawalReason.USER_REQUEST)
                        .build()
        );
        deleteMember(member);
    }

    private void validateNotAdminWithdrawal(final Member member) {
        if (member.isAdmin()) {
            throw new MemberException(CANNOT_WITHDRAW_SELF);
        }
    }

    public void withdrawByAdmin(final Long adminId, final Long memberId, final ForceDeleteMemberRequest request) {
        validateNotSelfWithdrawal(adminId, memberId);
        // 관리자끼리 동시에 서로를 탈퇴시켜 활성 관리자가 0명이 되지 않도록, 활성 관리자 행을 먼저 잠근 뒤 대상 행을 잠근다.
        final List<Member> activeAdmins = memberRepository.findAllByRoleForUpdate(ROLE_관리자);
        final Member admin = getValidateRequesterActiveAdmin(adminId, activeAdmins);
        final Member member = getActiveMemberForUpdate(memberId, ALREADY_WITHDRAWN_MEMBER);

        memberWithdrawalHistoryRepository.save(
                MemberWithdrawalHistory.builder()
                        .memberId(member.getId())
                        .reason(request.reason())
                        .detail(request.detail())
                        .adminId(adminId)
                        .build()
        );
        adminActivityHistoryRepository.save(
                AdminActivityHistory.builder()
                        .type(AdminActivityType.MEMBER_WITHDRAWN_BY_ADMIN)
                        .actor(admin)
                        .target(member)
                        .summary("%s님의 계정이 탈퇴 처리됨".formatted(member.getName()))
                        .build()
        );
        deleteMember(member);
    }

    private void validateNotSelfWithdrawal(final Long adminId, final Long memberId) {
        if (adminId.equals(memberId)) {
            throw new MemberException(CANNOT_WITHDRAW_SELF);
        }
    }

    public void changeRoles(final Long adminId, final Long memberId, final MemberRolesChangeRequest request) {
        validateRolesChangeRequest(adminId, memberId, request);
        // 관리자 권한 해제가 동시에 일어나 활성 관리자가 0명이 되지 않도록, 탈퇴와 같은 순서(관리자 행 → 대상 행)로 잠근다.
        final List<Member> activeAdmins = memberRepository.findAllByRoleForUpdate(ROLE_관리자);
        final Member admin = getValidateRequesterActiveAdmin(adminId, activeAdmins);
        final Member member = getActiveMemberForUpdate(memberId, WITHDRAWN_MEMBER_NOT_MODIFIABLE);
        validateRolesChangeTarget(member, request);
        releaseOrRejectBlockingAssignments(member, request);

        final Set<MemberRoleType> beforeRoles = member.getBaseRoles();
        member.changeBaseRoles(request.roles());
        adminActivityHistoryRepository.save(
                AdminActivityHistory.builder()
                        .type(AdminActivityType.MEMBER_ROLES_CHANGED)
                        .actor(admin)
                        .target(member)
                        .summary(rolesChangedSummary(member, beforeRoles, request.roles()))
                        .build()
        );
    }

    private String rolesChangedSummary(final Member member, final Set<MemberRoleType> beforeRoles,
                                       final Set<MemberRoleType> afterRoles) {
        final String afterNames = roleNames(afterRoles);
        return "%s님의 역할이 %s에서 %s%s 변경됨".formatted(
                member.getName(), roleNames(beforeRoles), afterNames, directionParticle(afterNames));
    }

    private String roleNames(final Set<MemberRoleType> roles) {
        if (roles.isEmpty()) {
            return NO_ROLE;
        }
        return roles.stream()
                .sorted(Comparator.comparingLong(MemberRoleType::getId))
                .map(role -> role.name().substring(ROLE_PREFIX.length()))
                .collect(Collectors.joining(", "));
    }

    // "으로/로": 받침이 없거나 ㄹ 받침이면 "로", 그 외 받침은 "으로"
    private String directionParticle(final String word) {
        final char last = word.charAt(word.length() - 1);
        if (last < '가' || last > '힣') {
            return "로";
        }
        final int finalConsonant = (last - '가') % 28;
        return finalConsonant == 0 || finalConsonant == 8 ? "로" : "으로";
    }

    private void validateRolesChangeTarget(final Member member, final MemberRolesChangeRequest request) {
        if (member.isFakeMember()) {
            throw new MemberException(FAKE_MEMBER_NOT_MANAGEABLE);
        }
        if (!member.getBaseRoles().equals(request.currentRoles())) {
            throw new MemberException(ROLE_CHANGE_CONFLICT);
        }
    }

    private void releaseOrRejectBlockingAssignments(final Member member, final MemberRolesChangeRequest request) {
        final RoleChangeBlockersResponse blockers = roleChangeBlockerConvenience.findBlockers(member.getId(),
                member.getBaseRoles(), request.roles());
        if (!blockers.hasBlockers()) {
            return;
        }
        if (!request.releaseAssignments()) {
            throw new MemberException(ROLE_CHANGE_BLOCKED_BY_ASSIGNMENT);
        }
        releaseBlockingAssignments(member.getId(), blockers);
    }

    // 조회 API로 보여준 배정만 해제한다. 팀장이면 팀장 없는 팀이 되며, 지난 대회의 배정은 대상이 아니다.
    private void releaseBlockingAssignments(final Long memberId, final RoleChangeBlockersResponse blockers) {
        final List<Long> teamIds = blockers.teams().stream()
                .map(TeamMembership::teamId)
                .toList();
        if (!teamIds.isEmpty()) {
            teamMemberConvenience.deleteAllByMemberIdInTeams(memberId, teamIds);
        }
        final List<Long> contestMemberIds = blockers.staffAssignments().stream()
                .map(StaffAssignment::contestMemberId)
                .toList();
        if (!contestMemberIds.isEmpty()) {
            contestMemberConvenience.deleteAllByIds(contestMemberIds);
        }
    }

    private void validateRolesChangeRequest(final Long adminId, final Long memberId,
                                            final MemberRolesChangeRequest request) {
        validateBaseRoles(request.currentRoles(), true);
        validateBaseRoles(request.roles(), false);
        if (request.currentRoles().equals(request.roles())) {
            throw new MemberException(SAME_ROLE);
        }
        if (adminId.equals(memberId)) {
            throw new MemberException(CANNOT_CHANGE_OWN_ROLE);
        }
    }

    private void validateBaseRoles(final Set<MemberRoleType> roles, final boolean emptyAllowed) {
        if (!emptyAllowed && roles.isEmpty()) {
            throw new MemberException(BASE_ROLES_REQUIRED);
        }
        if (roles.contains(ROLE_관리자)) {
            throw new MemberException(ADMIN_ROLE_NOT_BASE_ROLE);
        }
    }

    public void changeAdminPermission(final Long adminId, final Long memberId,
                                      final AdminPermissionChangeRequest request) {
        validateNotOwnAdminPermissionChange(adminId, memberId);
        final List<Member> activeAdmins = memberRepository.findAllByRoleForUpdate(ROLE_관리자);
        final Member admin = getValidateRequesterActiveAdmin(adminId, activeAdmins);
        final Member member = getActiveMemberForUpdate(memberId, WITHDRAWN_MEMBER_ADMIN_PERMISSION_NOT_MODIFIABLE);
        validateAdminPermissionTarget(member, request);

        if (request.isAdmin()) {
            member.grantAdmin();
        } else {
            member.revokeAdmin();
        }
        adminActivityHistoryRepository.save(
                AdminActivityHistory.builder()
                        .type(request.isAdmin()
                                ? AdminActivityType.ADMIN_PERMISSION_GRANTED
                                : AdminActivityType.ADMIN_PERMISSION_REVOKED)
                        .actor(admin)
                        .target(member)
                        .summary(request.isAdmin()
                                ? "%s님에게 관리자 권한이 부여됨".formatted(member.getName())
                                : "%s님의 관리자 권한이 회수됨".formatted(member.getName()))
                        .build()
        );
    }

    private void validateNotOwnAdminPermissionChange(final Long adminId, final Long memberId) {
        if (adminId.equals(memberId)) {
            throw new MemberException(CANNOT_CHANGE_OWN_ADMIN_PERMISSION);
        }
    }

    private void validateAdminPermissionTarget(final Member member, final AdminPermissionChangeRequest request) {
        if (member.isFakeMember()) {
            throw new MemberException(FAKE_MEMBER_ADMIN_PERMISSION_NOT_MANAGEABLE);
        }
        if (member.isAdmin() == request.isAdmin()) {
            throw new MemberException(ADMIN_PERMISSION_UNCHANGED);
        }
        if (!request.isAdmin() && member.getBaseRoles().isEmpty()) {
            throw new MemberException(BASE_ROLE_REQUIRED);
        }
    }

    // @Secured 검사 후 락을 기다리는 동안 권한이 해제될 수 있어, 잠긴 활성 관리자 목록으로 요청자를 다시 확인한다.
    // 요청자 본인은 대상이 될 수 없으므로, 이 검증을 통과하면 처리 후에도 활성 관리자가 최소 한 명 남는다.
    private Member getValidateRequesterActiveAdmin(final Long adminId, final List<Member> activeAdmins) {
        return activeAdmins.stream()
                .filter(admin -> admin.getId().equals(adminId))
                .findFirst()
                .orElseThrow(() -> new MemberException(NOT_ADMIN));
    }

    private Member getActiveMemberForUpdate(final Long memberId, final MemberExceptionType withdrawnExceptionType) {
        return memberRepository.findByIdForUpdate(memberId)
                .orElseThrow(() -> {
                    final boolean isWithdrawn = memberConvenience.findByIdIncludingDeleted(memberId).isPresent();
                    return new MemberException(isWithdrawn ? withdrawnExceptionType : NOT_FOUND_MEMBER);
                });
    }

    private void deleteMember(final Member member) {
        if (member.isSocialMember()) {
            unlinkGoogleAccount(member.getId());
        }
        memberRepository.delete(member);
    }

    public void updateGithubUrl(final Long memberId, final GithubUrlUpdateRequest request) {
        final Member member = memberConvenience.getValidateExistMember(memberId);
        member.updateGithubUrl(request.githubUrl());
    }

    public void updateProfileVisibility(final Long memberId, final ProfileVisibilityUpdateRequest request) {
        final Member member = memberConvenience.getValidateExistMember(memberId);
        member.updateProfileVisibility(request.isProfilePublic());
    }

    private void unlinkGoogleAccount(final Long memberId) {
        googleTokenManager.get(memberId).ifPresent(token -> {
            try {
                googleTokenManager.revoke(googleTokenManager.refreshAccessToken(token.refreshToken()));
            } catch (Exception ignored) {
            } finally {
                googleTokenManager.delete(memberId);
            }
        });
    }

    private void validateStudentIdUpdatable(final Member member) {
        if (!member.isSocialMember() || !member.isPusanEmail() || member.getStudentId() != null) {
            throw new MemberException(CANNOT_UPDATE_STUDENT_ID);
        }
    }

    private void checkEmailAuthLimit(final String email) {
        final Long count = authRedisUtil.incrementWithTtl(emailAuthCountKey(email), AUTH_ATTEMPT_TTL, TimeUnit.DAYS);

        if (count > MAX_AUTH_ATTEMPTS) {
            throw new MemberException(EMAIL_AUTH_LIMIT_EXCEEDED);
        }
    }

    public void modifyProfileImage(final Member member, final MultipartFile image) {
        fileImageCommandService.replaceImageFile(image, member.getId(), MEMBER, PROFILE);
    }

    public void deleteProfileImage(final Member member) {
        fileImageCommandService.deleteIfExists(member.getId(), MEMBER, PROFILE);
    }
}

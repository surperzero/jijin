package com.xianmu.family.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xianmu.common.exception.BusinessException;
import com.xianmu.common.result.R;
import com.xianmu.family.entity.Family;
import com.xianmu.family.entity.FamilyApproval;
import com.xianmu.family.entity.FamilyContribution;
import com.xianmu.family.entity.FamilyMember;
import com.xianmu.family.feign.TradeFeignClient;
import com.xianmu.family.feign.dto.PortfolioDTO;
import com.xianmu.family.mapper.FamilyApprovalMapper;
import com.xianmu.family.mapper.FamilyContributionMapper;
import com.xianmu.family.mapper.FamilyMapper;
import com.xianmu.family.mapper.FamilyMemberMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FamilyService {

    private static final String FAMILY_NOT_FOUND = "Family not found";
    private static final String INVALID_INVITE_CODE = "Invalid invite code";
    private static final String ALREADY_FAMILY_MEMBER = "User is already a family member";
    private static final String PENDING_JOIN_REQUEST_EXISTS = "A pending join request already exists";
    private static final String JOIN_REQUEST_DETAIL = "Request to join family";
    private static final String MEMBER_NOT_FOUND = "Family member not found";
    private static final String INVALID_TRADE_DETAIL = "Invalid trade detail format";
    private static final String APPROVAL_NOT_FOUND = "Approval not found";
    private static final String APPROVAL_ALREADY_HANDLED = "Approval has already been processed";
    private static final String APPROVAL_PERMISSION_DENIED = "No permission to approve this request";
    private static final String CREATE_FAMILY_PORTFOLIO_FAILED = "Failed to create family portfolio";
    private static final String INVALID_CONTRIBUTION_AMOUNT = "Contribution amount must be greater than 0";
    private static final String PERSONAL_BALANCE_INSUFFICIENT = "Insufficient personal balance";
    private static final String INVALID_WITHDRAW_AMOUNT = "Withdraw amount must be greater than 0";
    private static final String FAMILY_BALANCE_INSUFFICIENT = "Insufficient family balance";
    private static final String APPROVAL_DATA_INCOMPLETE = "Approval data is incomplete";
    private static final String FAMILY_TRADE_FAILED = "Failed to execute family trade";
    private static final String ADD_FAMILY_POSITION_FAILED = "Failed to add family position";
    private static final String QUERY_TRADE_RECORDS_FAILED = "Failed to query trade records";
    private static final String ADMIN_PERMISSION_REQUIRED = "Administrator permission required";
    private static final String NOT_FAMILY_MEMBER = "User is not a family member";

    private final FamilyMapper familyMapper;
    private final FamilyMemberMapper memberMapper;
    private final FamilyApprovalMapper approvalMapper;
    private final FamilyContributionMapper contributionMapper;
    private final TradeFeignClient tradeFeignClient;

    @Transactional
    public Family create(Long userId, String name) {
        Family family = new Family();
        family.setName(name);
        family.setCreatorId(userId);
        family.setInviteCode(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        family.setMemberCount(1);
        family.setTotalAsset(BigDecimal.ZERO);
        family.setBalance(BigDecimal.ZERO);
        family.setStatus(1);
        familyMapper.insert(family);

        FamilyMember member = new FamilyMember();
        member.setFamilyId(family.getId());
        member.setUserId(userId);
        member.setRole(1);
        memberMapper.insert(member);

        return family;
    }

    public Family getById(Long familyId, Long userId) {
        ensureMember(familyId, userId);
        return requireFamily(familyId);
    }

    public Family getByInviteCode(String inviteCode) {
        return familyMapper.selectOne(
                new LambdaQueryWrapper<Family>().eq(Family::getInviteCode, inviteCode));
    }

    public void applyToJoin(Long userId, String inviteCode) {
        Family family = getByInviteCode(inviteCode);
        if (family == null) {
            throw new BusinessException(INVALID_INVITE_CODE);
        }

        FamilyMember existing = findMember(family.getId(), userId);
        if (existing != null) {
            throw new BusinessException(ALREADY_FAMILY_MEMBER);
        }

        FamilyApproval pending = approvalMapper.selectOne(
                new LambdaQueryWrapper<FamilyApproval>()
                        .eq(FamilyApproval::getFamilyId, family.getId())
                        .eq(FamilyApproval::getApplicantId, userId)
                        .eq(FamilyApproval::getType, 4)
                        .eq(FamilyApproval::getStatus, 0));
        if (pending != null) {
            throw new BusinessException(PENDING_JOIN_REQUEST_EXISTS);
        }

        createApproval(family.getId(), userId, 4, null, JOIN_REQUEST_DETAIL);
    }

    @Transactional
    public void addMember(Long familyId, Long userId, Integer role) {
        FamilyMember member = new FamilyMember();
        member.setFamilyId(familyId);
        member.setUserId(userId);
        member.setRole(role);
        member.setJoinedAt(LocalDateTime.now());
        memberMapper.insert(member);

        Family family = requireFamily(familyId);
        family.setMemberCount(family.getMemberCount() + 1);
        familyMapper.updateById(family);
    }

    public Family getMyFamily(Long userId) {
        List<FamilyMember> members = memberMapper.selectList(
                new LambdaQueryWrapper<FamilyMember>()
                        .eq(FamilyMember::getUserId, userId)
                        .orderByDesc(FamilyMember::getId)
                        .last("LIMIT 1"));
        if (members.isEmpty()) {
            return null;
        }
        return familyMapper.selectById(members.get(0).getFamilyId());
    }

    public List<FamilyMember> getMembers(Long familyId, Long userId) {
        ensureMember(familyId, userId);
        return memberMapper.selectList(
                new LambdaQueryWrapper<FamilyMember>().eq(FamilyMember::getFamilyId, familyId));
    }

    public void setMemberRole(Long familyId, Long operatorId, Long targetUserId, Integer role) {
        checkAdmin(familyId, operatorId);
        FamilyMember member = findMember(familyId, targetUserId);
        if (member == null) {
            throw new BusinessException(MEMBER_NOT_FOUND);
        }
        member.setRole(role);
        memberMapper.updateById(member);
    }

    @Transactional
    public void removeMember(Long familyId, Long operatorId, Long targetUserId) {
        checkAdmin(familyId, operatorId);
        FamilyMember member = findMember(familyId, targetUserId);
        if (member == null) {
            throw new BusinessException(MEMBER_NOT_FOUND);
        }
        memberMapper.deleteById(member.getId());

        Family family = requireFamily(familyId);
        family.setMemberCount(Math.max(0, family.getMemberCount() - 1));
        familyMapper.updateById(family);
    }

    public FamilyApproval createApproval(Long familyId, Long applicantId, Integer type, Long targetPortfolioId, String detail) {
        requireFamily(familyId);
        if (type != 4) {
            ensureMember(familyId, applicantId);
        }

        FamilyMember member = findMember(familyId, applicantId);
        if (member != null && member.getRole() == 1 && (type == 1 || type == 2)) {
            String[] parts = detail.split(",");
            if (parts.length < 7) {
                throw new BusinessException(INVALID_TRADE_DETAIL);
            }
            Map<String, Object> tradeBody = new HashMap<>();
            tradeBody.put("portfolioId", targetPortfolioId);
            tradeBody.put("code", parts[0].trim());
            tradeBody.put("name", parts[1].trim());
            tradeBody.put("type", Integer.parseInt(parts[2].trim()));
            tradeBody.put("direction", Integer.parseInt(parts[3].trim()));
            tradeBody.put("quantity", parts[4].trim());
            tradeBody.put("price", parts[5].trim());
            tradeBody.put("amount", parts[6].trim());
            doFamilyTrade(familyId, tradeBody);

            FamilyApproval approval = new FamilyApproval();
            approval.setFamilyId(familyId);
            approval.setApplicantId(applicantId);
            approval.setType(type);
            approval.setTargetPortfolioId(targetPortfolioId);
            approval.setDetail(detail);
            approval.setStatus(1);
            approval.setApproverId(applicantId);
            approval.setCreatedAt(LocalDateTime.now());
            approval.setApprovedAt(LocalDateTime.now());
            approvalMapper.insert(approval);
            return approval;
        }

        FamilyApproval approval = new FamilyApproval();
        approval.setFamilyId(familyId);
        approval.setApplicantId(applicantId);
        approval.setType(type);
        approval.setTargetPortfolioId(targetPortfolioId);
        approval.setDetail(detail);
        approval.setStatus(0);
        approval.setCreatedAt(LocalDateTime.now());
        approvalMapper.insert(approval);
        return approval;
    }

    public List<FamilyApproval> listApprovals(Long familyId, Long userId) {
        checkAdmin(familyId, userId);
        return approvalMapper.selectList(
                new LambdaQueryWrapper<FamilyApproval>()
                        .eq(FamilyApproval::getFamilyId, familyId)
                        .orderByDesc(FamilyApproval::getCreatedAt));
    }

    @Transactional
    public void handleApprovalWithJoin(Long approvalId, Long approverId, Integer status) {
        FamilyApproval approval = approvalMapper.selectById(approvalId);
        if (approval == null) {
            throw new BusinessException(APPROVAL_NOT_FOUND);
        }
        if (approval.getStatus() != 0) {
            throw new BusinessException(APPROVAL_ALREADY_HANDLED);
        }

        FamilyMember approver = findMember(approval.getFamilyId(), approverId);
        if (approver == null || approver.getRole() != 1) {
            throw new BusinessException(APPROVAL_PERMISSION_DENIED);
        }

        if (status == 1 && (approval.getType() == 1 || approval.getType() == 2)) {
            executeFamilyTradeFromApproval(approval);
        }

        approval.setStatus(status);
        approval.setApproverId(approverId);
        approval.setApprovedAt(LocalDateTime.now());
        approvalMapper.updateById(approval);

        if (status == 1 && approval.getType() == 4) {
            addMember(approval.getFamilyId(), approval.getApplicantId(), 2);
        }
    }

    public PortfolioDTO createFamilyPortfolio(Long familyId, Long userId, String name,
                                              String description, Integer type, BigDecimal initialAmount) {
        checkAdmin(familyId, userId);
        Map<String, Object> body = new HashMap<>();
        body.put("familyId", familyId);
        body.put("userId", userId);
        body.put("name", name);
        body.put("description", description);
        body.put("type", type);
        body.put("initialAmount", initialAmount);
        R<PortfolioDTO> res = tradeFeignClient.createFamilyPortfolio(body);
        if (res.getCode() != 200) {
            throw new BusinessException(CREATE_FAMILY_PORTFOLIO_FAILED);
        }
        return res.getData();
    }

    public List<PortfolioDTO> getFamilyPortfolios(Long familyId, Long userId) {
        ensureMember(familyId, userId);
        R<List<PortfolioDTO>> res = tradeFeignClient.listByFamily(familyId);
        return res.getData();
    }

    public void updateFamilyPortfolio(Long familyId, Long userId, Long portfolioId,
                                      String name, String description, Integer visibility) {
        checkAdmin(familyId, userId);
        Map<String, Object> body = new HashMap<>();
        if (name != null) {
            body.put("name", name);
        }
        if (description != null) {
            body.put("description", description);
        }
        if (visibility != null) {
            body.put("visibility", visibility);
        }
        tradeFeignClient.updateFamilyPortfolio(portfolioId, body);
    }

    public void deleteFamilyPortfolio(Long familyId, Long userId, Long portfolioId) {
        checkAdmin(familyId, userId);
        tradeFeignClient.deleteFamilyPortfolio(portfolioId);
    }

    @Transactional
    public void contribute(Long familyId, Long userId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(INVALID_CONTRIBUTION_AMOUNT);
        }
        ensureMember(familyId, userId);

        Map<String, Object> deductBody = new HashMap<>();
        deductBody.put("userId", userId);
        deductBody.put("amount", amount);
        R<?> deductRes = tradeFeignClient.deductBalance(deductBody);
        if (deductRes.getCode() != 200) {
            throw new BusinessException(PERSONAL_BALANCE_INSUFFICIENT);
        }

        Family family = requireFamily(familyId);
        family.setBalance(family.getBalance().add(amount));
        familyMapper.updateById(family);

        FamilyContribution contribution = new FamilyContribution();
        contribution.setFamilyId(familyId);
        contribution.setUserId(userId);
        contribution.setAmount(amount);
        contribution.setType(1);
        contribution.setCreatedAt(LocalDateTime.now());
        contributionMapper.insert(contribution);
    }

    @Transactional
    public void withdraw(Long familyId, Long userId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(INVALID_WITHDRAW_AMOUNT);
        }
        checkAdmin(familyId, userId);

        Family family = requireFamily(familyId);
        if (family.getBalance().compareTo(amount) < 0) {
            throw new BusinessException(FAMILY_BALANCE_INSUFFICIENT);
        }

        family.setBalance(family.getBalance().subtract(amount));
        familyMapper.updateById(family);

        Map<String, Object> addBody = new HashMap<>();
        addBody.put("userId", userId);
        addBody.put("amount", amount);
        tradeFeignClient.addBalance(addBody);

        FamilyContribution contribution = new FamilyContribution();
        contribution.setFamilyId(familyId);
        contribution.setUserId(userId);
        contribution.setAmount(amount);
        contribution.setType(2);
        contribution.setCreatedAt(LocalDateTime.now());
        contributionMapper.insert(contribution);
    }

    public List<FamilyContribution> getContributions(Long familyId, Long userId) {
        ensureMember(familyId, userId);
        return contributionMapper.selectList(
                new LambdaQueryWrapper<FamilyContribution>()
                        .eq(FamilyContribution::getFamilyId, familyId)
                        .orderByDesc(FamilyContribution::getCreatedAt));
    }

    public void executeFamilyTrade(Long familyId, Long userId, Map<String, Object> tradeBody) {
        checkAdmin(familyId, userId);
        doFamilyTrade(familyId, tradeBody);
    }

    private void executeFamilyTradeFromApproval(FamilyApproval approval) {
        if (approval.getTargetPortfolioId() == null || approval.getDetail() == null) {
            throw new BusinessException(APPROVAL_DATA_INCOMPLETE);
        }
        try {
            String[] parts = approval.getDetail().split(",");
            if (parts.length < 7) {
                throw new BusinessException(INVALID_TRADE_DETAIL);
            }
            Map<String, Object> tradeBody = new HashMap<>();
            tradeBody.put("portfolioId", approval.getTargetPortfolioId());
            tradeBody.put("code", parts[0].trim());
            tradeBody.put("name", parts[1].trim());
            tradeBody.put("type", Integer.parseInt(parts[2].trim()));
            tradeBody.put("direction", Integer.parseInt(parts[3].trim()));
            tradeBody.put("quantity", parts[4].trim());
            tradeBody.put("price", parts[5].trim());
            tradeBody.put("amount", parts[6].trim());
            doFamilyTrade(approval.getFamilyId(), tradeBody);
        } catch (NumberFormatException e) {
            log.error("Failed to parse trade detail: {}", approval.getDetail(), e);
            throw new BusinessException(INVALID_TRADE_DETAIL);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to execute family trade", e);
            throw new BusinessException(FAMILY_TRADE_FAILED + ": " + e.getMessage());
        }
    }

    private void doFamilyTrade(Long familyId, Map<String, Object> tradeBody) {
        Family family = requireFamily(familyId);
        int direction = Integer.parseInt(tradeBody.get("direction").toString());

        if (direction == 1) {
            BigDecimal amount = new BigDecimal(tradeBody.get("amount").toString());
            if (family.getBalance().compareTo(amount) < 0) {
                throw new BusinessException(
                        FAMILY_BALANCE_INSUFFICIENT + ", current=" + family.getBalance() + ", required=" + amount);
            }
            family.setBalance(family.getBalance().subtract(amount));
            familyMapper.updateById(family);
        }

        Map<String, Object> orderBody = new HashMap<>(tradeBody);
        orderBody.put("userId", family.getCreatorId());
        R<?> tradeRes = tradeFeignClient.createFamilyOrder(orderBody);
        if (tradeRes.getCode() != 200) {
            throw new BusinessException(FAMILY_TRADE_FAILED + ": " + tradeRes.getMsg());
        }

        if (direction == 2) {
            BigDecimal amount = new BigDecimal(tradeBody.get("amount").toString());
            family.setBalance(family.getBalance().add(amount));
            familyMapper.updateById(family);
        }
    }

    public void addFamilyPosition(Long familyId, Long userId, Long portfolioId,
                                  String code, String name, Integer assetType,
                                  BigDecimal quantity, BigDecimal price) {
        checkAdmin(familyId, userId);
        Map<String, Object> body = new HashMap<>();
        body.put("userId", userId);
        body.put("portfolioId", portfolioId);
        body.put("code", code);
        body.put("name", name);
        body.put("assetType", assetType);
        body.put("quantity", quantity);
        body.put("price", price);
        R<?> res = tradeFeignClient.addFamilyPosition(body);
        if (res.getCode() != 200) {
            throw new BusinessException(ADD_FAMILY_POSITION_FAILED + ": " + res.getMsg());
        }
    }

    public Map<String, Object> getFamilyPortfolioOrders(Long familyId, Long userId, Long portfolioId, int page, int size) {
        ensureMember(familyId, userId);
        R<Map<String, Object>> res = tradeFeignClient.listOrdersByPortfolio(portfolioId, page, size);
        if (res.getCode() != 200) {
            throw new BusinessException(QUERY_TRADE_RECORDS_FAILED);
        }
        return res.getData();
    }

    private Family requireFamily(Long familyId) {
        Family family = familyMapper.selectById(familyId);
        if (family == null) {
            throw new BusinessException(FAMILY_NOT_FOUND);
        }
        return family;
    }

    private FamilyMember findMember(Long familyId, Long userId) {
        return memberMapper.selectOne(
                new LambdaQueryWrapper<FamilyMember>()
                        .eq(FamilyMember::getFamilyId, familyId)
                        .eq(FamilyMember::getUserId, userId));
    }

    private FamilyMember ensureMember(Long familyId, Long userId) {
        requireFamily(familyId);
        FamilyMember member = findMember(familyId, userId);
        if (member == null) {
            throw new BusinessException(NOT_FAMILY_MEMBER);
        }
        return member;
    }

    private void checkAdmin(Long familyId, Long userId) {
        FamilyMember member = ensureMember(familyId, userId);
        if (member.getRole() != 1) {
            throw new BusinessException(ADMIN_PERMISSION_REQUIRED);
        }
    }
}

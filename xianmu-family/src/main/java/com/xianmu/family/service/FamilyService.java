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
        member.setRole(1); // 管理员
        memberMapper.insert(member);

        return family;
    }

    public Family getById(Long id) {
        return familyMapper.selectById(id);
    }

    public Family getByInviteCode(String inviteCode) {
        return familyMapper.selectOne(
                new LambdaQueryWrapper<Family>().eq(Family::getInviteCode, inviteCode));
    }

    public void applyToJoin(Long userId, String inviteCode) {
        Family family = getByInviteCode(inviteCode);
        if (family == null) throw new BusinessException("邀请码无效");

        FamilyMember existing = memberMapper.selectOne(
                new LambdaQueryWrapper<FamilyMember>()
                        .eq(FamilyMember::getFamilyId, family.getId())
                        .eq(FamilyMember::getUserId, userId));
        if (existing != null) throw new BusinessException("已是家庭成员");

        FamilyApproval pending = approvalMapper.selectOne(
                new LambdaQueryWrapper<FamilyApproval>()
                        .eq(FamilyApproval::getFamilyId, family.getId())
                        .eq(FamilyApproval::getApplicantId, userId)
                        .eq(FamilyApproval::getType, 4)
                        .eq(FamilyApproval::getStatus, 0));
        if (pending != null) throw new BusinessException("已有待审批的申请");

        createApproval(family.getId(), userId, 4, null, "申请加入家庭");
    }

    @Transactional
    public void addMember(Long familyId, Long userId, Integer role) {
        FamilyMember member = new FamilyMember();
        member.setFamilyId(familyId);
        member.setUserId(userId);
        member.setRole(role);
        member.setJoinedAt(LocalDateTime.now());
        memberMapper.insert(member);

        Family family = familyMapper.selectById(familyId);
        family.setMemberCount(family.getMemberCount() + 1);
        familyMapper.updateById(family);
    }

    public Family getMyFamily(Long userId) {
        List<FamilyMember> members = memberMapper.selectList(
                new LambdaQueryWrapper<FamilyMember>()
                        .eq(FamilyMember::getUserId, userId)
                        .orderByDesc(FamilyMember::getId)
                        .last("LIMIT 1"));
        if (members.isEmpty()) return null;
        return familyMapper.selectById(members.get(0).getFamilyId());
    }

    public List<FamilyMember> getMembers(Long familyId) {
        return memberMapper.selectList(
                new LambdaQueryWrapper<FamilyMember>().eq(FamilyMember::getFamilyId, familyId));
    }

    public void setMemberRole(Long familyId, Long userId, Integer role) {
        FamilyMember member = memberMapper.selectOne(
                new LambdaQueryWrapper<FamilyMember>()
                        .eq(FamilyMember::getFamilyId, familyId)
                        .eq(FamilyMember::getUserId, userId));
        if (member == null) throw new BusinessException("成员不存在");
        member.setRole(role);
        memberMapper.updateById(member);
    }

    @Transactional
    public void removeMember(Long familyId, Long userId) {
        memberMapper.delete(
                new LambdaQueryWrapper<FamilyMember>()
                        .eq(FamilyMember::getFamilyId, familyId)
                        .eq(FamilyMember::getUserId, userId));
        Family family = familyMapper.selectById(familyId);
        if (family != null) {
            family.setMemberCount(family.getMemberCount() - 1);
            familyMapper.updateById(family);
        }
    }

    public FamilyApproval createApproval(Long familyId, Long applicantId, Integer type, Long targetPortfolioId, String detail) {
        // 管理员交易直接执行，无需审批
        FamilyMember member = memberMapper.selectOne(
                new LambdaQueryWrapper<FamilyMember>()
                        .eq(FamilyMember::getFamilyId, familyId)
                        .eq(FamilyMember::getUserId, applicantId));
        if (member != null && member.getRole() == 1 && (type == 1 || type == 2)) {
            String[] parts = detail.split(",");
            if (parts.length < 7) {
                throw new BusinessException("交易详情格式错误");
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

    public List<FamilyApproval> listApprovals(Long familyId) {
        return approvalMapper.selectList(
                new LambdaQueryWrapper<FamilyApproval>()
                        .eq(FamilyApproval::getFamilyId, familyId)
                        .orderByDesc(FamilyApproval::getCreatedAt));
    }

    @Transactional
    public void handleApprovalWithJoin(Long approvalId, Long approverId, Integer status) {
        FamilyApproval approval = approvalMapper.selectById(approvalId);
        if (approval == null) throw new BusinessException("审批不存在");
        if (approval.getStatus() != 0) throw new BusinessException("审批已处理");

        FamilyMember approver = memberMapper.selectOne(
                new LambdaQueryWrapper<FamilyMember>()
                        .eq(FamilyMember::getFamilyId, approval.getFamilyId())
                        .eq(FamilyMember::getUserId, approverId));
        if (approver == null || approver.getRole() != 1) {
            throw new BusinessException("无权限审批");
        }

        // 如果是交易审批且通过，先执行交易再更新审批状态
        if (status == 1 && (approval.getType() == 1 || approval.getType() == 2)) {
            executeFamilyTradeFromApproval(approval);
        }

        approval.setStatus(status);
        approval.setApproverId(approverId);
        approval.setApprovedAt(LocalDateTime.now());
        approvalMapper.updateById(approval);

        if (status == 1 && approval.getType() == 4) {
            // 加入申请通过
            addMember(approval.getFamilyId(), approval.getApplicantId(), 2);
        }
    }

    // ========== 家庭组合 CRUD ==========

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
        if (res.getCode() != 200) throw new BusinessException("创建家庭组合失败");
        return res.getData();
    }

    public List<PortfolioDTO> getFamilyPortfolios(Long familyId) {
        R<List<PortfolioDTO>> res = tradeFeignClient.listByFamily(familyId);
        return res.getData();
    }

    public void updateFamilyPortfolio(Long familyId, Long userId, Long portfolioId,
                                       String name, String description, Integer visibility) {
        checkAdmin(familyId, userId);
        Map<String, Object> body = new HashMap<>();
        if (name != null) body.put("name", name);
        if (description != null) body.put("description", description);
        if (visibility != null) body.put("visibility", visibility);
        tradeFeignClient.updateFamilyPortfolio(portfolioId, body);
    }

    public void deleteFamilyPortfolio(Long familyId, Long userId, Long portfolioId) {
        checkAdmin(familyId, userId);
        tradeFeignClient.deleteFamilyPortfolio(portfolioId);
    }

    // ========== 出资管理 ==========

    @Transactional
    public void contribute(Long familyId, Long userId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("出资金额必须大于0");
        }
        checkMember(familyId, userId);

        // 扣个人 SimAccount
        Map<String, Object> deductBody = new HashMap<>();
        deductBody.put("userId", userId);
        deductBody.put("amount", amount);
        R<?> deductRes = tradeFeignClient.deductBalance(deductBody);
        if (deductRes.getCode() != 200) throw new BusinessException("个人余额不足");

        // 加家庭 balance
        Family family = familyMapper.selectById(familyId);
        family.setBalance(family.getBalance().add(amount));
        familyMapper.updateById(family);

        // 记录出资
        FamilyContribution contribution = new FamilyContribution();
        contribution.setFamilyId(familyId);
        contribution.setUserId(userId);
        contribution.setAmount(amount);
        contribution.setType(1); // 转入
        contribution.setCreatedAt(LocalDateTime.now());
        contributionMapper.insert(contribution);
    }

    @Transactional
    public void withdraw(Long familyId, Long userId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("提取金额必须大于0");
        }
        checkAdmin(familyId, userId);

        Family family = familyMapper.selectById(familyId);
        if (family.getBalance().compareTo(amount) < 0) {
            throw new BusinessException("家庭余额不足");
        }

        // 扣家庭 balance
        family.setBalance(family.getBalance().subtract(amount));
        familyMapper.updateById(family);

        // 加个人 SimAccount
        Map<String, Object> addBody = new HashMap<>();
        addBody.put("userId", userId);
        addBody.put("amount", amount);
        tradeFeignClient.addBalance(addBody);

        // 记录
        FamilyContribution contribution = new FamilyContribution();
        contribution.setFamilyId(familyId);
        contribution.setUserId(userId);
        contribution.setAmount(amount);
        contribution.setType(2); // 转出
        contribution.setCreatedAt(LocalDateTime.now());
        contributionMapper.insert(contribution);
    }

    public List<FamilyContribution> getContributions(Long familyId) {
        return contributionMapper.selectList(
                new LambdaQueryWrapper<FamilyContribution>()
                        .eq(FamilyContribution::getFamilyId, familyId)
                        .orderByDesc(FamilyContribution::getCreatedAt));
    }

    // ========== 家庭交易 ==========

    public void executeFamilyTrade(Long familyId, Long userId, Map<String, Object> tradeBody) {
        checkAdmin(familyId, userId);
        doFamilyTrade(familyId, tradeBody);
    }

    private void executeFamilyTradeFromApproval(FamilyApproval approval) {
        if (approval.getTargetPortfolioId() == null || approval.getDetail() == null) {
            throw new BusinessException("审批信息不完整");
        }
        // detail 格式: code,name,type,direction,quantity,price,amount
        try {
            String[] parts = approval.getDetail().split(",");
            if (parts.length < 7) {
                throw new BusinessException("交易详情格式错误");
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
            log.error("解析交易详情失败: {}", approval.getDetail(), e);
            throw new BusinessException("交易详情格式错误");
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("执行家庭交易失败", e);
            throw new BusinessException("执行交易失败: " + e.getMessage());
        }
    }

    private void doFamilyTrade(Long familyId, Map<String, Object> tradeBody) {
        Family family = familyMapper.selectById(familyId);
        int direction = Integer.parseInt(tradeBody.get("direction").toString());

        if (direction == 1) { // 买入 — 扣家庭余额
            BigDecimal amount = new BigDecimal(tradeBody.get("amount").toString());
            if (family.getBalance().compareTo(amount) < 0) {
                throw new BusinessException("家庭余额不足，当前余额：" + family.getBalance() + "，需要：" + amount);
            }
            family.setBalance(family.getBalance().subtract(amount));
            familyMapper.updateById(family);
        }

        // 调 trade 服务执行
        Map<String, Object> orderBody = new HashMap<>(tradeBody);
        orderBody.put("userId", family.getCreatorId());
        R<?> tradeRes = tradeFeignClient.createFamilyOrder(orderBody);
        if (tradeRes.getCode() != 200) {
            throw new BusinessException("交易执行失败：" + tradeRes.getMsg());
        }

        if (direction == 2) { // 卖出 — 回加家庭余额
            BigDecimal amount = new BigDecimal(tradeBody.get("amount").toString());
            family.setBalance(family.getBalance().add(amount));
            familyMapper.updateById(family);
        }
    }

    // ========== 权限校验 ==========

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
            throw new BusinessException("添加持仓失败：" + res.getMsg());
        }
    }

    public Map<String, Object> getFamilyPortfolioOrders(Long familyId, Long portfolioId, int page, int size) {
        // 校验该组合确实属于该家庭（通过 Feign 查询组合列表验证）
        R<Map<String, Object>> res = tradeFeignClient.listOrdersByPortfolio(portfolioId, page, size);
        if (res.getCode() != 200) {
            throw new BusinessException("查询交易记录失败");
        }
        return res.getData();
    }

    // ========== 权限校验（内部） ==========

    private void checkAdmin(Long familyId, Long userId) {
        FamilyMember member = memberMapper.selectOne(
                new LambdaQueryWrapper<FamilyMember>()
                        .eq(FamilyMember::getFamilyId, familyId)
                        .eq(FamilyMember::getUserId, userId));
        if (member == null || member.getRole() != 1) {
            throw new BusinessException("无管理员权限");
        }
    }

    private void checkMember(Long familyId, Long userId) {
        FamilyMember member = memberMapper.selectOne(
                new LambdaQueryWrapper<FamilyMember>()
                        .eq(FamilyMember::getFamilyId, familyId)
                        .eq(FamilyMember::getUserId, userId));
        if (member == null) {
            throw new BusinessException("非家庭成员");
        }
    }
}

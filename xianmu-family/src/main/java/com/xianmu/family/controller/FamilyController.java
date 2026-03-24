package com.xianmu.family.controller;

import com.xianmu.common.result.R;
import com.xianmu.family.entity.Family;
import com.xianmu.family.entity.FamilyApproval;
import com.xianmu.family.entity.FamilyContribution;
import com.xianmu.family.entity.FamilyMember;
import com.xianmu.family.feign.dto.PortfolioDTO;
import com.xianmu.family.service.FamilyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/family")
@RequiredArgsConstructor
public class FamilyController {

    private static final String FAMILY_NOT_FOUND = "Family not found";
    private static final String JOIN_REQUEST_SUBMITTED = "Join request submitted";

    private final FamilyService familyService;

    @PostMapping
    public R<Family> create(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, String> body) {
        return R.ok(familyService.create(userId, body.get("name")));
    }

    @GetMapping("/{id}")
    public R<Family> get(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        Family family = familyService.getById(id, userId);
        return family != null ? R.ok(family) : R.fail(FAMILY_NOT_FOUND);
    }

    @PostMapping("/join/{inviteCode}")
    public R<?> join(@RequestHeader("X-User-Id") Long userId, @PathVariable String inviteCode) {
        familyService.applyToJoin(userId, inviteCode);
        return R.ok(JOIN_REQUEST_SUBMITTED);
    }

    @GetMapping("/my")
    public R<Family> getMyFamily(@RequestHeader("X-User-Id") Long userId) {
        Family family = familyService.getMyFamily(userId);
        return family != null ? R.ok(family) : R.ok(null);
    }

    @GetMapping("/{id}/members")
    public R<List<FamilyMember>> getMembers(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return R.ok(familyService.getMembers(id, userId));
    }

    @GetMapping("/{id}/portfolios")
    public R<List<PortfolioDTO>> getFamilyPortfolios(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return R.ok(familyService.getFamilyPortfolios(id, userId));
    }

    @PutMapping("/{id}/member/{targetUserId}/role")
    public R<?> setRole(@RequestHeader("X-User-Id") Long userId,
                        @PathVariable Long id,
                        @PathVariable Long targetUserId,
                        @RequestBody Map<String, Integer> body) {
        familyService.setMemberRole(id, userId, targetUserId, body.get("role"));
        return R.ok();
    }

    @DeleteMapping("/{id}/member/{targetUserId}")
    public R<?> removeMember(@RequestHeader("X-User-Id") Long userId,
                             @PathVariable Long id,
                             @PathVariable Long targetUserId) {
        familyService.removeMember(id, userId, targetUserId);
        return R.ok();
    }

    @PostMapping("/{id}/approval")
    public R<FamilyApproval> createApproval(@RequestHeader("X-User-Id") Long userId,
                                            @PathVariable Long id,
                                            @RequestBody Map<String, Object> body) {
        return R.ok(familyService.createApproval(
                id,
                userId,
                Integer.parseInt(body.get("type").toString()),
                body.get("targetPortfolioId") != null ? Long.parseLong(body.get("targetPortfolioId").toString()) : null,
                (String) body.get("detail")));
    }

    @GetMapping("/{id}/approval/list")
    public R<List<FamilyApproval>> listApprovals(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return R.ok(familyService.listApprovals(id, userId));
    }

    @PutMapping("/approval/{approvalId}")
    public R<?> handleApproval(@RequestHeader("X-User-Id") Long userId,
                               @PathVariable Long approvalId,
                               @RequestBody Map<String, Integer> body) {
        familyService.handleApprovalWithJoin(approvalId, userId, body.get("status"));
        return R.ok();
    }

    @PostMapping("/{id}/portfolio")
    public R<PortfolioDTO> createFamilyPortfolio(@RequestHeader("X-User-Id") Long userId,
                                                 @PathVariable Long id,
                                                 @RequestBody Map<String, Object> body) {
        return R.ok(familyService.createFamilyPortfolio(
                id,
                userId,
                (String) body.get("name"),
                (String) body.get("description"),
                body.get("type") != null ? Integer.parseInt(body.get("type").toString()) : 1,
                body.get("initialAmount") != null ? new BigDecimal(body.get("initialAmount").toString()) : BigDecimal.ZERO));
    }

    @PutMapping("/{id}/portfolio/{portfolioId}")
    public R<?> updateFamilyPortfolio(@RequestHeader("X-User-Id") Long userId,
                                      @PathVariable Long id,
                                      @PathVariable Long portfolioId,
                                      @RequestBody Map<String, Object> body) {
        familyService.updateFamilyPortfolio(
                id,
                userId,
                portfolioId,
                (String) body.get("name"),
                (String) body.get("description"),
                body.get("visibility") != null ? Integer.parseInt(body.get("visibility").toString()) : null);
        return R.ok();
    }

    @DeleteMapping("/{id}/portfolio/{portfolioId}")
    public R<?> deleteFamilyPortfolio(@RequestHeader("X-User-Id") Long userId,
                                      @PathVariable Long id,
                                      @PathVariable Long portfolioId) {
        familyService.deleteFamilyPortfolio(id, userId, portfolioId);
        return R.ok();
    }

    @PostMapping("/{id}/contribute")
    public R<?> contribute(@RequestHeader("X-User-Id") Long userId,
                           @PathVariable Long id,
                           @RequestBody Map<String, Object> body) {
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        familyService.contribute(id, userId, amount);
        return R.ok();
    }

    @PostMapping("/{id}/withdraw")
    public R<?> withdraw(@RequestHeader("X-User-Id") Long userId,
                         @PathVariable Long id,
                         @RequestBody Map<String, Object> body) {
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        familyService.withdraw(id, userId, amount);
        return R.ok();
    }

    @GetMapping("/{id}/contributions")
    public R<List<FamilyContribution>> getContributions(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return R.ok(familyService.getContributions(id, userId));
    }

    @PostMapping("/{id}/trade")
    public R<?> familyTrade(@RequestHeader("X-User-Id") Long userId,
                            @PathVariable Long id,
                            @RequestBody Map<String, Object> body) {
        familyService.executeFamilyTrade(id, userId, body);
        return R.ok();
    }

    @PostMapping("/{id}/position/add")
    public R<?> addPosition(@RequestHeader("X-User-Id") Long userId,
                            @PathVariable Long id,
                            @RequestBody Map<String, Object> body) {
        Long portfolioId = Long.parseLong(body.get("portfolioId").toString());
        String code = (String) body.get("code");
        String name = (String) body.get("name");
        Integer assetType = Integer.parseInt(body.get("assetType").toString());
        BigDecimal quantity = new BigDecimal(body.get("quantity").toString());
        BigDecimal price = new BigDecimal(body.get("price").toString());
        familyService.addFamilyPosition(id, userId, portfolioId, code, name, assetType, quantity, price);
        return R.ok();
    }

    @GetMapping("/{id}/portfolio/{portfolioId}/orders")
    public R<Map<String, Object>> getPortfolioOrders(@RequestHeader("X-User-Id") Long userId,
                                                     @PathVariable Long id,
                                                     @PathVariable Long portfolioId,
                                                     @RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return R.ok(familyService.getFamilyPortfolioOrders(id, userId, portfolioId, page, size));
    }
}

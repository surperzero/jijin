package com.xianmu.goal.controller;

import com.xianmu.common.result.R;
import com.xianmu.goal.entity.InvestGoal;
import com.xianmu.goal.feign.dto.PortfolioDTO;
import com.xianmu.goal.service.GoalService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/goal")
@RequiredArgsConstructor
public class GoalController {

    private static final String GOAL_NOT_FOUND = "Goal not found";

    private final GoalService goalService;

    @PostMapping
    public R<InvestGoal> create(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, Object> body) {
        String deadlineStr = body.get("deadline") != null ? body.get("deadline").toString() : null;
        LocalDate deadline = null;
        if (deadlineStr != null && !deadlineStr.isEmpty()) {
            deadline = deadlineStr.contains("T")
                    ? LocalDate.parse(deadlineStr.substring(0, 10))
                    : LocalDate.parse(deadlineStr);
        }
        return R.ok(goalService.create(
                userId,
                (String) body.get("name"),
                Integer.parseInt(body.get("scene").toString()),
                new BigDecimal(body.get("targetAmount").toString()),
                deadline,
                body.get("riskLevel") != null ? Integer.parseInt(body.get("riskLevel").toString()) : null));
    }

    @GetMapping("/list")
    public R<List<InvestGoal>> list(@RequestHeader("X-User-Id") Long userId) {
        return R.ok(goalService.listByUser(userId));
    }

    @GetMapping("/{id}")
    public R<InvestGoal> get(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        InvestGoal goal = goalService.getById(userId, id);
        return goal != null ? R.ok(goal) : R.fail(GOAL_NOT_FOUND);
    }

    @PutMapping("/{id}")
    public R<?> update(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id, @RequestBody InvestGoal goal) {
        goalService.update(userId, id, goal);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<?> delete(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        goalService.delete(userId, id);
        return R.ok();
    }

    @GetMapping("/{id}/portfolios")
    public R<List<PortfolioDTO>> getGoalPortfolios(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return R.ok(goalService.getGoalPortfolios(userId, id));
    }

    @GetMapping("/{id}/unlinked-portfolios")
    public R<List<PortfolioDTO>> getUnlinkedPortfolios(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return R.ok(goalService.getUnlinkedPortfolios(userId, id));
    }

    @PostMapping("/{id}/bindPortfolio")
    public R<?> bindPortfolio(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id, @RequestParam Long portfolioId) {
        goalService.bindPortfolio(userId, id, portfolioId);
        return R.ok();
    }

    @PostMapping("/{id}/unbindPortfolio")
    public R<?> unbindPortfolio(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id, @RequestParam Long portfolioId) {
        goalService.unbindPortfolio(userId, id, portfolioId);
        return R.ok();
    }

    @GetMapping("/{id}/progress")
    public R<Map<String, Object>> progress(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return R.ok(goalService.getProgress(userId, id));
    }
}

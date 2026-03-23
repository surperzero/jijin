package com.xianmu.goal.feign;

import com.xianmu.common.result.R;
import com.xianmu.goal.feign.dto.PortfolioDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "xianmu-trade", path = "/feign/trade")
public interface TradeFeignClient {

    @GetMapping("/portfolio/{id}")
    R<PortfolioDTO> getPortfolio(@PathVariable("id") Long id);

    @GetMapping("/portfolio/goal/{goalId}")
    R<List<PortfolioDTO>> listByGoal(@PathVariable("goalId") Long goalId);

    @GetMapping("/portfolio/unlinked/{userId}")
    R<List<PortfolioDTO>> listUnlinked(@PathVariable("userId") Long userId);

    @PostMapping("/portfolio/{id}/bindGoal")
    R<?> bindToGoal(@PathVariable("id") Long id, @RequestParam("goalId") Long goalId);

    @PostMapping("/portfolio/{id}/unbindGoal")
    R<?> unbindFromGoal(@PathVariable("id") Long id);
}

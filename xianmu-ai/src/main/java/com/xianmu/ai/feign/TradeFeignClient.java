package com.xianmu.ai.feign;

import com.xianmu.ai.feign.dto.PortfolioDTO;
import com.xianmu.ai.feign.dto.PositionDTO;
import com.xianmu.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "xianmu-trade", path = "/feign/trade")
public interface TradeFeignClient {

    @GetMapping("/portfolio/{id}")
    R<PortfolioDTO> getPortfolio(@PathVariable("id") Long id);

    @GetMapping("/position/{portfolioId}")
    R<List<PositionDTO>> getPositions(@PathVariable("portfolioId") Long portfolioId);
}

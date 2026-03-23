package com.xianmu.family.feign;

import com.xianmu.common.result.R;
import com.xianmu.family.feign.dto.PortfolioDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@FeignClient(name = "xianmu-trade", path = "/feign/trade")
public interface TradeFeignClient {

    @GetMapping("/portfolio/user/{userId}")
    R<List<PortfolioDTO>> listByUser(@PathVariable("userId") Long userId);

    @PostMapping("/portfolio/family")
    R<PortfolioDTO> createFamilyPortfolio(@RequestBody Map<String, Object> body);

    @GetMapping("/portfolio/family/{familyId}")
    R<List<PortfolioDTO>> listByFamily(@PathVariable("familyId") Long familyId);

    @PutMapping("/portfolio/family/{id}")
    R<?> updateFamilyPortfolio(@PathVariable("id") Long id, @RequestBody Map<String, Object> body);

    @DeleteMapping("/portfolio/family/{id}")
    R<?> deleteFamilyPortfolio(@PathVariable("id") Long id);

    @PostMapping("/order/create-family")
    R<?> createFamilyOrder(@RequestBody Map<String, Object> body);

    @PostMapping("/sim-account/deduct")
    R<?> deductBalance(@RequestBody Map<String, Object> body);

    @PostMapping("/sim-account/add")
    R<?> addBalance(@RequestBody Map<String, Object> body);

    @PostMapping("/position/add-family")
    R<?> addFamilyPosition(@RequestBody Map<String, Object> body);

    @GetMapping("/order/portfolio/{portfolioId}")
    R<Map<String, Object>> listOrdersByPortfolio(@PathVariable("portfolioId") Long portfolioId,
                                                  @RequestParam("page") int page,
                                                  @RequestParam("size") int size);
}

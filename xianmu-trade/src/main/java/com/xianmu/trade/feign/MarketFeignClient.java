package com.xianmu.trade.feign;

import com.xianmu.common.result.R;
import com.xianmu.trade.feign.dto.MarketFundDTO;
import com.xianmu.trade.feign.dto.MarketStockDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "xianmu-market", path = "/feign/market")
public interface MarketFeignClient {

    @GetMapping("/stock/{code}")
    R<MarketStockDTO> getStock(@PathVariable("code") String code);

    @GetMapping("/fund/{code}")
    R<MarketFundDTO> getFund(@PathVariable("code") String code);

    @GetMapping("/fund/{code}/realtime")
    R<MarketFundDTO> getFundRealtime(@PathVariable("code") String code);
}

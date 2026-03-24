package com.xianmu.common.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@Component
@ConfigurationProperties(prefix = "xianmu.jwt")
public class JwtProperties {

    @NotBlank
    private String secret = "xianmu-dev-secret-key-change-me-before-production!!";

    private long accessExpireMs = 24 * 60 * 60 * 1000L;

    private long refreshExpireMs = 7 * 24 * 60 * 60 * 1000L;
}

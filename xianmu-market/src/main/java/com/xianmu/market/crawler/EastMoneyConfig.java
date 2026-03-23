package com.xianmu.market.crawler;

import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.config.RequestConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Configuration
public class EastMoneyConfig {

    @Bean("eastMoneyRestTemplate")
    public RestTemplate eastMoneyRestTemplate() {
        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectionRequestTimeout(10, TimeUnit.SECONDS)
                .setResponseTimeout(15, TimeUnit.SECONDS)
                .build();

        CloseableHttpClient httpClient = HttpClients.custom()
                .setDefaultRequestConfig(requestConfig)
                .build();

        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory(httpClient);

        RestTemplate restTemplate = new RestTemplate(factory);

        // 设置默认字符集为UTF-8，避免中文乱码
        restTemplate.getMessageConverters().stream()
                .filter(c -> c instanceof StringHttpMessageConverter)
                .map(c -> (StringHttpMessageConverter) c)
                .forEach(c -> c.setDefaultCharset(StandardCharsets.UTF_8));

        // 请求拦截器：设置默认请求头
        ClientHttpRequestInterceptor headerInterceptor = (request, body, execution) -> {
            HttpHeaders headers = request.getHeaders();
            if (!headers.containsKey("Referer")) {
                headers.set("Referer", "http://fund.eastmoney.com/");
            }
            if (!headers.containsKey("User-Agent")) {
                headers.set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
            }
            // 执行请求并修复响应中无效的Content-Type（东方财富部分接口返回 charset=UTF-8,gbk）
            ClientHttpResponse response = execution.execute(request, body);
            return new CharsetFixClientHttpResponse(response);
        };

        restTemplate.setInterceptors(List.of(headerInterceptor));
        return restTemplate;
    }

    /**
     * 包装响应，修复东方财富返回的无效Content-Type（如 charset=UTF-8,gbk）
     */
    private static class CharsetFixClientHttpResponse implements ClientHttpResponse {
        private final ClientHttpResponse delegate;
        private HttpHeaders fixedHeaders;

        CharsetFixClientHttpResponse(ClientHttpResponse delegate) {
            this.delegate = delegate;
        }

        @Override
        public HttpStatusCode getStatusCode() throws IOException {
            return delegate.getStatusCode();
        }

        @Override
        public String getStatusText() throws IOException {
            return delegate.getStatusText();
        }

        @Override
        public void close() {
            delegate.close();
        }

        @Override
        public InputStream getBody() throws IOException {
            return delegate.getBody();
        }

        @Override
        public HttpHeaders getHeaders() {
            if (fixedHeaders == null) {
                HttpHeaders original = delegate.getHeaders();
                String ct = original.getFirst(HttpHeaders.CONTENT_TYPE);
                if (ct != null && ct.contains(",gbk")) {
                    fixedHeaders = new HttpHeaders();
                    fixedHeaders.putAll(original);
                    fixedHeaders.set(HttpHeaders.CONTENT_TYPE, ct.replace(",gbk", ""));
                } else {
                    fixedHeaders = original;
                }
            }
            return fixedHeaders;
        }
    }
}

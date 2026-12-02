package com.ruoyi.framework.config;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 统一 JSON 响应的字符集为 UTF-8。
 *
 * Spring Boot 4 / Jackson 默认只返回 application/json，不再附加 charset。
 * 部分 H5、小程序和旧客户端在 Content-Type 没有 charset 时会按 ISO-8859-1 解码，
 * 中文就变成乱码。这里显式把 JSON 响应声明为 application/json;charset=UTF-8，
 * 页面（text/html）的编码不受影响。
 */
@Configuration
public class JacksonEncodingConfig implements WebMvcConfigurer
{
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters)
    {
        MediaType jsonUtf8 = new MediaType("application", "json", StandardCharsets.UTF_8);
        for (HttpMessageConverter<?> converter : converters)
        {
            if (converter instanceof JacksonJsonHttpMessageConverter jackson)
            {
                jackson.setSupportedMediaTypes(List.of(jsonUtf8, MediaType.APPLICATION_JSON));
            }
            else if (converter instanceof MappingJackson2HttpMessageConverter jackson)
            {
                jackson.setSupportedMediaTypes(List.of(jsonUtf8, MediaType.APPLICATION_JSON));
            }
        }
    }
}

package com.ruoyi.user.controller;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.alibaba.fastjson.JSON;
import com.ruoyi.user.domain.AdSlot;
import com.ruoyi.user.service.IAdConfigService;
import com.ruoyi.user.service.IAdSlotService;

/**
 * App 广告配置接口。
 *
 * GET /api/v1/ad/config 匿名可访问，支持 ETag/304；
 * GET /api/v1/ad-slots 兼容旧的广告位简单列表。
 *
 * @author edu
 */
@RestController
@RequestMapping("/api/v1")
public class ApiV1AdController
{
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Autowired
    private IAdConfigService adConfigService;

    @Autowired
    private IAdSlotService adSlotService;

    @GetMapping(value = "/ad/config", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> config(
            @RequestParam(value = "appVersion", required = false) String appVersion,
            @RequestParam(value = "channel", required = false) String channel,
            @RequestParam(value = "scene", required = false, defaultValue = "all") String scene,
            HttpServletRequest request)
    {
        Map<String, Object> data = adConfigService.buildPublicConfig(scene);
        int version = ((Number) data.get("version")).intValue();
        int ttl = ((Number) data.get("ttlSeconds")).intValue();

        // serverTime 每次都会变化，不能参与 ETag 计算，否则永远命中不了 304
        String stable = JSON.toJSONString(data);
        String etag = "\"ad-config-" + version + "-"
                + DigestUtils.md5DigestAsHex(stable.getBytes(StandardCharsets.UTF_8)).substring(0, 8) + "\"";
        CacheControl cacheControl = CacheControl.maxAge(ttl, TimeUnit.SECONDS).cachePrivate();

        if (etag.equals(request.getHeader("If-None-Match")))
        {
            return ResponseEntity.status(304).eTag(etag).cacheControl(cacheControl).build();
        }

        data.put("serverTime", OffsetDateTime.now(ZONE).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", 0);
        body.put("message", "ok");
        body.put("data", data);
        return ResponseEntity.ok().eTag(etag).cacheControl(cacheControl)
                .contentType(MediaType.APPLICATION_JSON).body(body);
    }

    /**
     * 兼容旧的简单广告位接口。
     */
    @GetMapping(value = "/ad-slots", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> slots()
    {
        List<AdSlot> list = adSlotService.selectEnabledSlots("all");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", 0);
        body.put("message", "ok");
        body.put("data", list);
        return body;
    }
}

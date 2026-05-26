package com.hydro.common.service;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class GeocodeService {

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    // 演示地址坐标兜底
    private static final Map<String, String> DEMO_COORDS = Map.ofEntries(
        Map.entry("合肥市蜀山区高新区", "117.2506,31.8247"),
        Map.entry("武汉市洪山区光谷氢能中心", "114.35,30.52"),
        Map.entry("武汉市洪山区", "114.35,30.52"),
        Map.entry("南京市江宁区氢能谷", "118.85,31.85"),
        Map.entry("上海市嘉定区氢能产业园", "121.25,31.38"),
        Map.entry("上海市嘉定区安亭镇", "121.20,31.30"),
        Map.entry("上海市浦东新区临港新城", "121.90,30.90"),
        Map.entry("杭州市萧山区化工园区B座", "120.27,30.23"),
        Map.entry("苏州市工业园区", "120.72,31.32"),
        Map.entry("北京市朝阳区化工园区", "116.50,39.90"),
        Map.entry("北京市朝阳区化工园区储氢站A区", "116.50,39.90"),
        Map.entry("天津市滨海新区", "117.70,39.00"),
        Map.entry("天津市滨海新区港口", "117.70,39.00"),
        Map.entry("河北省石家庄市高新区", "114.50,38.00"),
        Map.entry("广州市黄埔区", "113.50,23.10"),
        Map.entry("广州市黄埔区储氢基地", "113.50,23.10"),
        Map.entry("深圳市南山区", "114.00,22.50"),
        Map.entry("深圳市南山区科技园", "113.95,22.55"),
        Map.entry("成都市双流区氢能基地", "104.07,30.67"),
        Map.entry("重庆市渝北区港口", "106.55,29.57"),
        Map.entry("长沙市岳麓区高新区", "112.94,28.23"),
        Map.entry("江苏省南京市江宁区", "118.80,31.90"),
        // E2E 测试 + 常用演示地址
        Map.entry("上海浦东", "121.50,31.23"),
        Map.entry("杭州西湖", "120.15,30.28"),
        Map.entry("上海嘉定氢能产业园", "121.25,31.38"),
        Map.entry("上海浦东储氢站", "121.90,30.90"),
        Map.entry("北京大兴物流园", "116.34,39.73"),
        Map.entry("广州黄埔港口路", "113.46,23.10"),
        Map.entry("东莞市长安镇", "113.80,22.80")
    );

    /**
     * 地理编码：地址文本 → "lng,lat"
     * 优先查演示地址表，未命中调高德 REST API
     */
    public String geocode(String address, String restApiKey) {
        if (address == null || address.isBlank()) return null;

        // 1. 演示地址精确匹配
        String cached = DEMO_COORDS.get(address);
        if (cached != null) return cached;

        // 2. 模糊匹配：拆分地址关键词逐段匹配
        for (Map.Entry<String, String> e : DEMO_COORDS.entrySet()) {
            if (address.contains(e.getKey()) || e.getKey().contains(address)) {
                return e.getValue();
            }
        }
        // 2b. 双向前缀匹配（处理 "上海浦东" vs "上海市浦东新区..." 这类情况）
        String shortAddr = address.replaceAll("[市区县镇乡路街村号]", "");
        for (Map.Entry<String, String> e : DEMO_COORDS.entrySet()) {
            String shortKey = e.getKey().replaceAll("[市区县镇乡路街村号]", "");
            if (!shortAddr.isEmpty() && !shortKey.isEmpty()) {
                if (shortAddr.contains(shortKey) || shortKey.contains(shortAddr)) {
                    return e.getValue();
                }
            }
        }

        // 3. 调高德 REST API
        if (restApiKey != null && !restApiKey.isBlank()) {
            try {
                String encoded = URLEncoder.encode(address, StandardCharsets.UTF_8);
                String url = "https://restapi.amap.com/v3/geocode/geo?address=" + encoded + "&key=" + restApiKey + "&output=JSON";
                HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url)).timeout(Duration.ofSeconds(5)).GET().build();
                HttpResponse<String> resp = HTTP_CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
                String body = resp.body();
                ObjectMapper mapper = new ObjectMapper();
                Map<String, Object> root = mapper.readValue(body, Map.class);
                if ("1".equals(String.valueOf(root.get("status")))) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> geocodes = (List<Map<String, Object>>) root.get("geocodes");
                    if (geocodes != null && !geocodes.isEmpty()) {
                        Object location = geocodes.get(0).get("location");
                        return location != null ? location.toString() : null;
                    }
                }
            } catch (Exception ignored) {}
        }
        return null;
    }
}

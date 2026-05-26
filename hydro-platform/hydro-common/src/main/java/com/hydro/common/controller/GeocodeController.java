package com.hydro.common.controller;

import com.hydro.common.config.AmapConfig;
import com.hydro.common.core.Result;
import com.hydro.common.service.GeocodeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/common")
public class GeocodeController {

    @Autowired
    private AmapConfig amapConfig;

    @Autowired
    private GeocodeService geocodeService;

    @GetMapping("/geocode")
    public Result<double[]> geocode(@RequestParam String address) {
        String coords = geocodeService.geocode(address, amapConfig.getRestApiKey());
        if (coords == null) {
            return Result.error(502, "Geocode failed for: " + address);
        }
        String[] parts = coords.split(",");
        double lng = Double.parseDouble(parts[0]);
        double lat = Double.parseDouble(parts[1]);
        return Result.success(new double[]{lng, lat});
    }
}

package com.zepto.qc.controller;

import com.zepto.qc.darkstore.DarkStoreManager;
import com.zepto.qc.model.DarkStore;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/darkstores")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DarkStoreController {

    private final DarkStoreManager darkStoreManager;

    @GetMapping("/nearby")
    public List<DarkStore> getNearby(@RequestParam double x, @RequestParam double y,
                                      @RequestParam(defaultValue = "5") double maxDistanceKm) {
        return darkStoreManager.getNearbyStores(x, y, maxDistanceKm);
    }

    @PostMapping
    public DarkStore addStore(@RequestBody DarkStore store) {
        return darkStoreManager.addStore(store);
    }
}

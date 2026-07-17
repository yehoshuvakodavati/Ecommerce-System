package com.commerceflow.inventory.controller;

import com.commerceflow.common.dto.ApiResponse;
import com.commerceflow.inventory.dto.CreateWarehouseRequest;
import com.commerceflow.inventory.dto.WarehouseResponse;
import com.commerceflow.inventory.service.WarehouseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/warehouses")
@RequiredArgsConstructor
public class WarehouseController {

    private final WarehouseService warehouseService;

    @PostMapping
    public ResponseEntity<ApiResponse<WarehouseResponse>> createWarehouse(@Valid @RequestBody CreateWarehouseRequest request) {
        log.info("Create warehouse request: code={}", request.getCode());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(warehouseService.createWarehouse(request), "Warehouse created successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<WarehouseResponse>>> listWarehouses() {
        return ResponseEntity.ok(ApiResponse.success(warehouseService.listWarehouses()));
    }

    @GetMapping("/{code}")
    public ResponseEntity<ApiResponse<WarehouseResponse>> getByCode(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.success(warehouseService.getByCode(code)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteWarehouse(@PathVariable Long id) {
        warehouseService.deleteWarehouse(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Warehouse deleted successfully"));
    }
}

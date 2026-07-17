package com.commerceflow.inventory.service;

import com.commerceflow.common.exception.BusinessException;
import com.commerceflow.inventory.dto.CreateWarehouseRequest;
import com.commerceflow.inventory.dto.WarehouseResponse;
import com.commerceflow.inventory.entity.Warehouse;
import com.commerceflow.inventory.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;

    @Transactional
    public WarehouseResponse createWarehouse(CreateWarehouseRequest request) {
        if (warehouseRepository.existsByCode(request.getCode())) {
            throw BusinessException.alreadyExists("Warehouse", "code", request.getCode());
        }
        Warehouse warehouse = Warehouse.builder()
                .name(request.getName())
                .code(request.getCode())
                .address(request.getAddress())
                .city(request.getCity())
                .country(request.getCountry() != null ? request.getCountry() : "US")
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();
        Warehouse saved = warehouseRepository.save(warehouse);
        log.info("Created warehouse: id={}, code={}", saved.getId(), saved.getCode());
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<WarehouseResponse> listWarehouses() {
        return warehouseRepository.findByIsActiveTrue().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public WarehouseResponse getByCode(String code) {
        Warehouse warehouse = warehouseRepository.findByCode(code)
                .orElseThrow(() -> BusinessException.notFound("Warehouse", code));
        return mapToResponse(warehouse);
    }

    @Transactional
    public void deleteWarehouse(Long id) {
        if (!warehouseRepository.existsById(id)) {
            throw BusinessException.notFound("Warehouse", id);
        }
        warehouseRepository.deleteById(id);
        log.info("Deleted warehouse: id={}", id);
    }

    private WarehouseResponse mapToResponse(Warehouse warehouse) {
        return WarehouseResponse.builder()
                .id(warehouse.getId())
                .name(warehouse.getName())
                .code(warehouse.getCode())
                .address(warehouse.getAddress())
                .city(warehouse.getCity())
                .country(warehouse.getCountry())
                .isActive(warehouse.getIsActive())
                .build();
    }
}

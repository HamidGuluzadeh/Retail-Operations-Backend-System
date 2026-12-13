package com.retail.ops.inventory.service;

import com.retail.ops.inventory.dto.request.AdjustStockRequestDto;
import com.retail.ops.inventory.dto.request.DeductStockRequestDto;
import com.retail.ops.inventory.dto.request.ReceiveStockRequestDto;
import com.retail.ops.inventory.dto.request.RestoreStockRequestDto;
import com.retail.ops.inventory.dto.request.ReturnWriteOffRequestDto;
import com.retail.ops.inventory.dto.request.UpdateStockThresholdsRequestDto;
import com.retail.ops.inventory.dto.response.StoreInventoryResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;

public interface StoreInventoryService {

    Page<StoreInventoryResponseDto> getStoreInventories(String storeId, String keyword, String categoryId,
                                                        boolean lowStockOnly, Pageable pageable);

    StoreInventoryResponseDto getStoreInventoryById(String storeInventoryId);

    StoreInventoryResponseDto getStoreInventoryByStoreAndProduct(String storeId, String productId);

    StoreInventoryResponseDto updateThresholds(String storeInventoryId, UpdateStockThresholdsRequestDto request);

    StoreInventoryResponseDto adjustStock(AdjustStockRequestDto request);

    void reserveStock(String storeId, String productId, BigDecimal quantity);

    void releaseReservedStock(String storeId, String productId, BigDecimal quantity);

    void receiveStock(ReceiveStockRequestDto request);

    void deductStock(DeductStockRequestDto request);

    /**
     * Mənbə sənəd üzrə məxaric edilmiş stoku, məxaric zamanı istifadə olunmuş partiyalara geri yazır.
     */
    void restoreStock(RestoreStockRequestDto request);

    /**
     * Yararsız halda qaytarılmış malı qaytarma (+) və zayi (-) hərəkətləri kimi qeyd edir; qalıq dəyişmir.
     */
    void recordReturnWriteOff(ReturnWriteOffRequestDto request);

}

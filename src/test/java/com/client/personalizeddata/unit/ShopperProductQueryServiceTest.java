package com.client.personalizeddata.unit;

import com.client.personalizeddata.dto.ShopperProductsListResponse;
import com.client.personalizeddata.repository.ShopperProductRepository;
import com.client.personalizeddata.service.ShopperProductQueryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShopperProductQueryServiceTest {

    @Mock
    private ShopperProductRepository repository;

    @Test
    void nullLimitDefaultsToTen() {
        ShopperProductQueryService service = new ShopperProductQueryService(repository);
        when(repository.findByShopperId(eq("S-1"), isNull(), isNull(), eq(10)))
                .thenReturn(List.of());

        service.getProducts("S-1", null, null, null);

        verify(repository).findByShopperId("S-1", null, null, 10);
    }

    @Test
    void limitAboveMaxIsClampedToMax() {
        ShopperProductQueryService service = new ShopperProductQueryService(repository);
        when(repository.findByShopperId(eq("S-1"), isNull(), isNull(), eq(100)))
                .thenReturn(List.of());

        service.getProducts("S-1", null, null, 500);

        verify(repository).findByShopperId("S-1", null, null, 100);
    }

    @Test
    void blankFiltersAreTreatedAsAbsent() {
        ShopperProductQueryService service = new ShopperProductQueryService(repository);
        when(repository.findByShopperId(eq("S-1"), isNull(), isNull(), eq(10)))
                .thenReturn(List.of());

        ShopperProductsListResponse result = service.getProducts("S-1", "  ", "", null);

        assertThat(result.shopperId()).isEqualTo("S-1");
        verify(repository).findByShopperId("S-1", null, null, 10);
    }
}
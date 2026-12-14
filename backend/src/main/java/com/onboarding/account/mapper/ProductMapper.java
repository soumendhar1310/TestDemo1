package com.onboarding.account.mapper;

import com.onboarding.account.dto.product.ProductResponse;
import com.onboarding.account.model.Product;

public final class ProductMapper {

  private ProductMapper() {}

  public static ProductResponse toResponse(Product p) {
    return new ProductResponse(p.getId(), p.getProductCode(), p.getProductType(), p.getDisplayName(),
        p.getSummaryText(), p.getRateDescription(), p.getRateBasisPoints(), p.getAccessTermsText(), p.isActive(),
        p.getEffectiveFrom(), p.getEffectiveTo());
  }
}

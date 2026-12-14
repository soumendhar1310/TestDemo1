package com.onboarding.account.service;

import com.onboarding.account.dto.common.PageResponse;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.dto.product.ProductResponse;
import com.onboarding.account.mapper.ProductMapper;
import com.onboarding.account.model.Product;
import com.onboarding.account.model.ProductType;
import com.onboarding.account.repository.ProductRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public product catalogue (FR-001): active products with their rate and access terms. */
@Service
@Transactional(readOnly = true)
public class ProductService {

  private final ProductRepository products;
  private final PagingService paging;

  public ProductService(ProductRepository products, PagingService paging) {
    this.products = products;
    this.paging = paging;
  }

  /** With {@code ids}: a batch lookup (unknown ids omitted, one page). Otherwise a page, optionally by type. */
  public PageResponse<ProductResponse> list(ProductType type, List<UUID> ids, Integer page, Integer size) {
    if (ids != null && !ids.isEmpty()) {
      List<UUID> distinct = paging.batchIds(ids);
      List<ProductResponse> items = products.findByActiveTrueAndIdIn(distinct).stream()
          .filter(p -> type == null || p.getProductType() == type)
          .map(ProductMapper::toResponse).toList();
      return new PageResponse<>(items, 0, Math.max(items.size(), 1), items.size());
    }
    var pageable = paging.pageable(page, size, Sort.by("displayName").ascending());
    Page<Product> found = type == null ? products.findByActiveTrue(pageable)
        : products.findByActiveTrueAndProductType(type, pageable);
    return new PageResponse<>(found.getContent().stream().map(ProductMapper::toResponse).toList(),
        found.getNumber(), found.getSize(), found.getTotalElements());
  }

  public ProductResponse get(UUID id) {
    return products.findById(id).filter(Product::isActive).map(ProductMapper::toResponse)
        .orElseThrow(() -> new NotFoundException("Product not found"));
  }
}

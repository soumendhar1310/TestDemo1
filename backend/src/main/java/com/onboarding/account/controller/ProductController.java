package com.onboarding.account.controller;

import com.onboarding.account.dto.application.EligibilityRequirementsResponse;
import com.onboarding.account.dto.common.PageResponse;
import com.onboarding.account.dto.product.ProductResponse;
import com.onboarding.account.model.ProductType;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.EligibilityService;
import com.onboarding.account.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Mounted under {@code /api/v1} by {@code WebConfig}. */
@RestController
@RequestMapping("/products")
public class ProductController {

  private final ProductService products;
  private final EligibilityService eligibility;

  public ProductController(ProductService products, EligibilityService eligibility) {
    this.products = products;
    this.eligibility = eligibility;
  }

  @Operation(operationId = "listProducts")
  @GetMapping
  @SecurityRequirements
  public PageResponse<ProductResponse> list(@RequestParam(required = false) ProductType productType,
      @RequestParam(required = false) List<UUID> ids, @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size) {
    return products.list(productType, ids, page, size);
  }

  @Operation(operationId = "getProduct")
  @GetMapping("/{productId}")
  @SecurityRequirements
  public ProductResponse get(@PathVariable UUID productId) {
    return products.get(productId);
  }

  @Operation(operationId = "getEligibilityRequirements")
  @GetMapping("/{productId}/eligibility-requirements")
  public EligibilityRequirementsResponse eligibilityRequirements(@PathVariable UUID productId,
      @Parameter(hidden = true) CurrentUser user) {
    return eligibility.requirements(productId, user);
  }
}

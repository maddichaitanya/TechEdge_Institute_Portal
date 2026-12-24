package com.techedge.portal.repository;

import java.math.BigDecimal;

// projection interface: the query below fills these getters by alias
public interface PlacementStats {
    Long getTotalPlaced();
    BigDecimal getHighestPackageLpa();
    Double getAveragePackageLpa();
}

package com.techedge.portal.repository;

import com.techedge.portal.entity.Offer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface OfferRepository extends JpaRepository<Offer,Long> {

    @Query("""
             select o from Course c join c.offers o
             where c.id = :courseId and o.active = true
             and o.validFrom <= :today and o.validTo >= :today
            """)
    List<Offer> findLiveOffersForCourse(@Param("courseId") Long courseId,
                                        @Param("today")LocalDate today);
    @Query("""
       select o from Offer o
       where o.active = true and o.validFrom <= :today and o.validTo >= :today
       order by o.discountPercentage desc
       """)
    List<Offer> findLive(@Param("today") LocalDate today);
    boolean existsByCouponCode(String couponCode);
    Optional<Offer> findByCouponCode(String couponCode);
}

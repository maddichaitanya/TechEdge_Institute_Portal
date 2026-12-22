package com.techedge.portal.service;

import com.techedge.portal.entity.Offer;
import com.techedge.portal.repository.OfferRepository;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
public class PricingService {

    private final OfferRepository offerRepository;

    public PricingService(OfferRepository offerRepository){
        this.offerRepository=offerRepository;
    }

    public List<Offer> liveOffers(Long courseId){
        return offerRepository.findLiveOffersForCourse(courseId, LocalDate.now());
    }

    public Optional<Offer> bestOffer(List<Offer> liveOffers){
        return liveOffers.stream().max(Comparator.comparing(Offer::getDiscountPercentage));
    }

    public BigDecimal applyDiscount(BigDecimal fee,Offer offer){
        BigDecimal factory=BigDecimal.valueOf(100).subtract(offer.getDiscountPercentage())
                .divide(BigDecimal.valueOf(100));

        return fee.multiply(factory).setScale(2, RoundingMode.HALF_UP);
    }
}

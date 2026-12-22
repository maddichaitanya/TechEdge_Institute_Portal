package com.techedge.portal.repository;

import com.techedge.portal.dto.request.CourseFilter;
import com.techedge.portal.entity.Course;
import org.springframework.data.jpa.domain.Specification;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.criteria.Predicate;

public final class CourseSpecifications {

    private CourseSpecifications(){

    }

    public  static Specification<Course> activeMatching(CourseFilter f){

        return (root,query,cb) -> {
            List<Predicate> p=new ArrayList<>();
            p.add(cb.isTrue(root.get("active")));
            if(f.category() != null) p.add(cb.equal(root.get("category"),f.category()));
            if(f.level() != null) p.add(cb.greaterThanOrEqualTo(root.get("fee"),f.minFee()));
            if(f.minFee() != null) p.add(cb.lessThanOrEqualTo(root.get("fee"),f.maxFee()));
            if(f.search() != null && !f.search().isBlank()){
                String like="%" + f.search().trim().toLowerCase()+"%";

                p.add(cb.or(
                        cb.like(cb.lower(root.get("title")),like),
                        cb.like(cb.lower(root.get("description")),like)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

}

package com.skillconnect.course.repository;

import com.skillconnect.course.model.CourseView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface CourseViewRepository extends JpaRepository<CourseView, Long> {

    boolean existsByCourseIdAndViewerIdAndViewedAtAfter(Long courseId, Long viewerId, Instant after);

    // rows: [courseId, totalViews]
    @Query("select v.courseId, count(v) from CourseView v where v.courseId in :ids group by v.courseId")
    List<Object[]> totalViews(@Param("ids") List<Long> ids);

    // rows: [courseId, distinct logged-in viewers]
    @Query("select v.courseId, count(distinct v.viewerId) from CourseView v "
            + "where v.courseId in :ids and v.viewerId is not null group by v.courseId")
    List<Object[]> uniqueViewers(@Param("ids") List<Long> ids);

    // rows: [courseId, views since :since]
    @Query("select v.courseId, count(v) from CourseView v "
            + "where v.courseId in :ids and v.viewedAt >= :since group by v.courseId")
    List<Object[]> viewsSince(@Param("ids") List<Long> ids, @Param("since") Instant since);

    // Every view since :since for the given courses; the service groups them into days
    @Query("select v.viewedAt from CourseView v where v.courseId in :ids and v.viewedAt >= :since")
    List<Instant> viewTimesSince(@Param("ids") List<Long> ids, @Param("since") Instant since);

}

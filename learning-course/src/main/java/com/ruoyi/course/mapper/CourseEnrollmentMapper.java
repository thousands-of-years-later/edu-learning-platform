package com.ruoyi.course.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.course.domain.CourseEnrollment;

public interface CourseEnrollmentMapper
{
    CourseEnrollment selectByUserAndCourse(@Param("userId") Long userId, @Param("courseId") Long courseId);

    int insertEnrollment(CourseEnrollment enrollment);

    List<Long> selectCourseIdsByUser(@Param("userId") Long userId);

    int countByCourse(@Param("courseId") Long courseId);
}

package com.ruoyi.course.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.course.domain.CourseEnrollment;

public interface CourseEnrollmentMapper
{
    CourseEnrollment selectByUserAndCourse(@Param("userId") Long userId, @Param("courseId") Long courseId);

    int insertEnrollment(CourseEnrollment enrollment);

    /** 退出课程：只删选课关系，学习进度/笔记/时长保留 */
    int deleteByUserAndCourse(@Param("userId") Long userId, @Param("courseId") Long courseId);

    List<Long> selectCourseIdsByUser(@Param("userId") Long userId);

    int countByCourse(@Param("courseId") Long courseId);
}

package com.ruoyi.course.domain;

import java.io.Serializable;
import java.util.Date;

/**
 * 课程购买/加入关系 learning_course_enrollment。
 * 唯一键 (user_id, course_id) 保证一个用户对一门课只有一条关系。
 */
public class CourseEnrollment implements Serializable
{
    private static final long serialVersionUID = 1L;

    public static final String SOURCE_FREE = "FREE";
    public static final String SOURCE_PURCHASE = "PURCHASE";

    private Long enrollmentId;
    private Long userId;
    private Long courseId;
    private Long orderId;
    private String source;
    private Date createTime;

    public Long getEnrollmentId()
    {
        return enrollmentId;
    }

    public void setEnrollmentId(Long enrollmentId)
    {
        this.enrollmentId = enrollmentId;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public Long getCourseId()
    {
        return courseId;
    }

    public void setCourseId(Long courseId)
    {
        this.courseId = courseId;
    }

    public Long getOrderId()
    {
        return orderId;
    }

    public void setOrderId(Long orderId)
    {
        this.orderId = orderId;
    }

    public String getSource()
    {
        return source;
    }

    public void setSource(String source)
    {
        this.source = source;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }
}

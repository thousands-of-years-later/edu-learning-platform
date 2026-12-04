package com.ruoyi.shopping.domain;

import java.io.Serializable;
import java.util.List;

/** 购物车多课结算请求体：{courseIds:[210,211]}。 */
public class CourseCartCheckoutRequest implements Serializable
{
    private static final long serialVersionUID = 1L;

    private List<Long> courseIds;

    public List<Long> getCourseIds()
    {
        return courseIds;
    }

    public void setCourseIds(List<Long> courseIds)
    {
        this.courseIds = courseIds;
    }
}

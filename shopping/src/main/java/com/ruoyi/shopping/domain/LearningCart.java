package com.ruoyi.shopping.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 课程购物车 learning_cart。
 *
 * 表里只存 user_id + course_id；课程名称/封面/价格/上下架与审核状态
 * 每次查询实时读取，避免课程改价或下架后购物车仍展示旧快照。
 * 其余字段是查询时带出的课程当前值，不落库。
 */
public class LearningCart implements Serializable
{
    private static final long serialVersionUID = 1L;

    private Long cartId;
    private Long userId;
    private Long courseId;
    private Date createTime;
    private Date updateTime;

    /** 以下为查询时关联出的课程当前值 */
    private String courseName;
    private String coverUrl;
    private BigDecimal price;
    private String status;
    private String auditStatus;
    private Long authorId;
    private String delFlag;
    private Integer enrolled;

    public Long getCartId()
    {
        return cartId;
    }

    public void setCartId(Long cartId)
    {
        this.cartId = cartId;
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

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }

    public Date getUpdateTime()
    {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime)
    {
        this.updateTime = updateTime;
    }

    public String getCourseName()
    {
        return courseName;
    }

    public void setCourseName(String courseName)
    {
        this.courseName = courseName;
    }

    public String getCoverUrl()
    {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl)
    {
        this.coverUrl = coverUrl;
    }

    public BigDecimal getPrice()
    {
        return price;
    }

    public void setPrice(BigDecimal price)
    {
        this.price = price;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getAuditStatus()
    {
        return auditStatus;
    }

    public void setAuditStatus(String auditStatus)
    {
        this.auditStatus = auditStatus;
    }

    public Long getAuthorId()
    {
        return authorId;
    }

    public void setAuthorId(Long authorId)
    {
        this.authorId = authorId;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }

    public Integer getEnrolled()
    {
        return enrolled;
    }

    public void setEnrolled(Integer enrolled)
    {
        this.enrolled = enrolled;
    }
}

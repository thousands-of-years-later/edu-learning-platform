package com.ruoyi.course.mapper;

import org.apache.ibatis.annotations.Param;
import com.ruoyi.course.domain.CategoryDeleteRequest;

/**
 * 课程类别删除申请数据层。
 *
 * @author edu
 */
public interface CategoryDeleteRequestMapper
{
    /**
     * 新增删除申请
     */
    int insertRequest(CategoryDeleteRequest request);

    /**
     * 按ID查询申请
     */
    CategoryDeleteRequest selectRequestById(Long requestId);

    /**
     * 统计某类别待审核的申请数量，避免重复提交
     */
    int countPendingByCategoryId(@Param("categoryId") Long categoryId, @Param("categoryType") String categoryType);

    /**
     * 更新审核结果，只允许从 PENDING 流转，防止重复审核
     */
    int updateAuditResult(@Param("requestId") Long requestId,
                          @Param("auditStatus") String auditStatus,
                          @Param("auditBy") String auditBy,
                          @Param("auditRemark") String auditRemark);
}

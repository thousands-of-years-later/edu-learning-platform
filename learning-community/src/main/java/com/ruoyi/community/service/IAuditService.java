package com.ruoyi.community.service;

import java.util.List;
import com.ruoyi.community.domain.AuditItem;

/**
 * 统一审核服务。
 *
 * @author edu
 */
public interface IAuditService
{
    /**
     * 查询课程与帖子的统一审核列表。
     *
     * @param item 过滤条件
     * @return 审核项
     */
    List<AuditItem> selectAuditList(AuditItem item);
}

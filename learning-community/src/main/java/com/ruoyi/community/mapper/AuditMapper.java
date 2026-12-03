package com.ruoyi.community.mapper;

import java.util.List;
import com.ruoyi.community.domain.AuditItem;

/**
 * 课程 + 帖子统一审核列表。
 *
 * @author edu
 */
public interface AuditMapper
{
    /**
     * 查询统一审核列表。
     *
     * @param item 过滤条件：itemType / auditStatus / keyword
     * @return 课程与帖子的审核项
     */
    List<AuditItem> selectAuditList(AuditItem item);
}

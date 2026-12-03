package com.ruoyi.community.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.community.domain.AuditItem;
import com.ruoyi.community.mapper.AuditMapper;
import com.ruoyi.community.service.IAuditService;

/**
 * 统一审核服务实现。
 *
 * @author edu
 */
@Service
public class AuditServiceImpl implements IAuditService
{
    @Autowired
    private AuditMapper auditMapper;

    @Override
    public List<AuditItem> selectAuditList(AuditItem item)
    {
        return auditMapper.selectAuditList(item);
    }
}

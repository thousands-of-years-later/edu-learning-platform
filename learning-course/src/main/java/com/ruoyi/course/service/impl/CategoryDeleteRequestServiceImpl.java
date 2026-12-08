package com.ruoyi.course.service.impl;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.course.domain.Category;
import com.ruoyi.course.domain.CategoryDeleteRequest;
import com.ruoyi.course.mapper.CategoryDeleteRequestMapper;
import com.ruoyi.course.mapper.CategoryMapper;
import com.ruoyi.course.service.ICategoryDeleteRequestService;
import com.ruoyi.course.service.ICategoryService;

/**
 * 课程类别删除申请服务实现。
 *
 * @author edu
 */
@Service
public class CategoryDeleteRequestServiceImpl implements ICategoryDeleteRequestService
{
    /** 只允许申请删除自己创建的最末级类别 */
    private static final int LEAF_LEVEL = 3;

    @Autowired
    private CategoryDeleteRequestMapper requestMapper;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private ICategoryService categoryService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitRequest(Long categoryId, String categoryType, String reason, Long requesterId, String requesterName)
    {
        if (categoryId == null)
        {
            throw new ServiceException("请选择要申请删除的类别");
        }
        String applyReason = StringUtils.trim(reason);
        if (StringUtils.isEmpty(applyReason))
        {
            throw new ServiceException("请填写申请删除的原因");
        }
        if (applyReason.length() > 500)
        {
            throw new ServiceException("申请原因不能超过500个字符");
        }

        Category category = categoryMapper.selectCategoryById(categoryId);
        if (StringUtils.isNull(category))
        {
            throw new ServiceException("类别不存在或已被删除");
        }
        if (!StringUtils.equals(categoryType, category.getCategoryType()))
        {
            throw new ServiceException("类别不属于当前模块，不能申请删除");
        }
        if (category.getLevel() == null || category.getLevel() != LEAF_LEVEL)
        {
            throw new ServiceException("只能申请删除自己创建的三级类别");
        }
        if (!StringUtils.equals(category.getCreateBy(), requesterName))
        {
            throw new ServiceException("只能申请删除自己创建的类别");
        }
        if (categoryMapper.countChildren(categoryId, categoryType) > 0)
        {
            throw new ServiceException(String.format("类别[%s]下还有子类别，不能申请删除", category.getCategoryName()));
        }
        if (categoryService.countContentByCategoryId(categoryId, categoryType) > 0)
        {
            throw new ServiceException(String.format("类别[%s]已关联内容，不能申请删除", category.getCategoryName()));
        }
        if (requestMapper.countPendingByCategoryId(categoryId, categoryType) > 0)
        {
            throw new ServiceException("该类别已有待审核的删除申请，请等待管理员处理");
        }

        CategoryDeleteRequest request = new CategoryDeleteRequest();
        request.setCategoryId(categoryId);
        request.setCategoryName(category.getCategoryName());
        request.setCategoryPath(buildCategoryPath(category, categoryType));
        request.setCategoryType(categoryType);
        request.setRequesterId(requesterId);
        request.setRequesterName(requesterName);
        request.setApplyReason(applyReason);
        requestMapper.insertRequest(request);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long requestId, String auditBy, String remark)
    {
        CategoryDeleteRequest request = getPendingRequest(requestId);
        // 审批时重新执行删除校验：申请提交后可能又新增了子类别或关联课程
        categoryService.deleteCategoryByIds(String.valueOf(request.getCategoryId()), request.getCategoryType());
        String auditRemark = StringUtils.isEmpty(StringUtils.trim(remark)) ? "审核通过" : StringUtils.trim(remark);
        int rows = requestMapper.updateAuditResult(requestId, "APPROVED", auditBy, auditRemark);
        if (rows == 0)
        {
            throw new ServiceException("该申请已被处理，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long requestId, String auditBy, String remark)
    {
        CategoryDeleteRequest request = getPendingRequest(requestId);
        String auditRemark = StringUtils.trim(remark);
        if (StringUtils.isEmpty(auditRemark))
        {
            throw new ServiceException("请填写驳回原因");
        }
        if (auditRemark.length() > 500)
        {
            throw new ServiceException("驳回原因不能超过500个字符");
        }
        int rows = requestMapper.updateAuditResult(requestId, "REJECTED", auditBy, auditRemark);
        if (rows == 0)
        {
            throw new ServiceException("该申请已被处理，请刷新后重试");
        }
    }

    private CategoryDeleteRequest getPendingRequest(Long requestId)
    {
        if (requestId == null)
        {
            throw new ServiceException("申请ID不能为空");
        }
        CategoryDeleteRequest request = requestMapper.selectRequestById(requestId);
        if (StringUtils.isNull(request))
        {
            throw new ServiceException("删除申请不存在");
        }
        if (!Category.TYPE_COURSE.equals(request.getCategoryType()))
        {
            throw new ServiceException("该申请不属于课程类别");
        }
        if (!"PENDING".equals(request.getAuditStatus()))
        {
            throw new ServiceException("该申请已被处理，请勿重复审核");
        }
        return request;
    }

    /**
     * 拼接「一级 / 二级 / 三级」路径，最多向上找三级。
     */
    private String buildCategoryPath(Category category, String categoryType)
    {
        List<String> names = new ArrayList<>();
        Category current = category;
        int depth = 0;
        while (current != null && depth < LEAF_LEVEL)
        {
            names.add(0, current.getCategoryName());
            Long parentId = current.getParentId();
            if (parentId == null || parentId == 0L)
            {
                break;
            }
            Category parent = categoryMapper.selectCategoryById(parentId);
            if (parent == null || !StringUtils.equals(categoryType, parent.getCategoryType()))
            {
                break;
            }
            current = parent;
            depth++;
        }
        return String.join(" / ", names);
    }
}

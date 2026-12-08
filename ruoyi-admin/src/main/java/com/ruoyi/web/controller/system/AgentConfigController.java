package com.ruoyi.web.controller.system;

import java.util.List;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.AgentConfig;
import com.ruoyi.system.service.IAgentConfigService;

/**
 * 系统管理 -> 智能体管理
 */
@Controller
@RequestMapping("/system/agent")
public class AgentConfigController extends BaseController
{
    private String prefix = "system/agent";

    @Autowired
    private IAgentConfigService agentConfigService;

    @GetMapping()
    @RequiresPermissions("system:agent:view")
    public String agent()
    {
        return prefix + "/agent";
    }

    @PostMapping("/list")
    @ResponseBody
    @RequiresPermissions("system:agent:view")
    public TableDataInfo list(AgentConfig agentConfig)
    {
        startPage();
        List<AgentConfig> list = agentConfigService.selectAgentConfigList(agentConfig);
        return getDataTable(list);
    }

    @GetMapping("/add")
    @RequiresPermissions("system:agent:add")
    public String add()
    {
        return prefix + "/add";
    }

    @PostMapping("/add")
    @ResponseBody
    @RequiresPermissions("system:agent:add")
    public AjaxResult addSave(AgentConfig agentConfig)
    {
        AjaxResult check = validate(agentConfig);
        if (check != null)
        {
            return check;
        }
        agentConfig.setCreateBy(getLoginName());
        try
        {
            return toAjax(agentConfigService.insertAgentConfig(agentConfig));
        }
        catch (DuplicateKeyException e)
        {
            return AjaxResult.error("智能体标识已存在，请换一个");
        }
    }

    @GetMapping("/edit/{agentId}")
    @RequiresPermissions("system:agent:edit")
    public String edit(@PathVariable Long agentId, ModelMap mmap)
    {
        AgentConfig agentConfig = agentConfigService.selectAgentConfigById(agentId);
        if (agentConfig == null)
        {
            throw new com.ruoyi.common.exception.ServiceException("智能体配置不存在");
        }
        agentConfig.setApiKeyMasked(agentConfigService.maskApiKey(agentConfig.getApiKey()));
        agentConfig.setApiKey(null);
        mmap.put("agent", agentConfig);
        return prefix + "/edit";
    }

    @PostMapping("/edit")
    @ResponseBody
    @RequiresPermissions("system:agent:edit")
    public AjaxResult editSave(AgentConfig agentConfig)
    {
        if (agentConfig.getAgentId() == null)
        {
            return AjaxResult.error("智能体ID不能为空");
        }
        AjaxResult check = validate(agentConfig);
        if (check != null)
        {
            return check;
        }
        agentConfig.setUpdateBy(getLoginName());
        try
        {
            return toAjax(agentConfigService.updateAgentConfig(agentConfig));
        }
        catch (DuplicateKeyException e)
        {
            return AjaxResult.error("智能体标识已存在，请换一个");
        }
    }

    @PostMapping("/remove")
    @ResponseBody
    @RequiresPermissions("system:agent:remove")
    @Log(title = "智能体管理", businessType = BusinessType.DELETE)
    public AjaxResult remove(String ids)
    {
        Long[] agentIds = Convert.toLongArray(ids);
        if (agentIds == null || agentIds.length == 0)
        {
            return AjaxResult.error("请选择要删除的记录");
        }
        return toAjax(agentConfigService.deleteAgentConfigByIds(agentIds));
    }

    @PostMapping("/setDefault/{agentId}")
    @ResponseBody
    @RequiresPermissions("system:agent:edit")
    @Log(title = "智能体管理", businessType = BusinessType.UPDATE)
    public AjaxResult setDefault(@PathVariable Long agentId)
    {
        return toAjax(agentConfigService.setDefault(agentId));
    }

    private AjaxResult validate(AgentConfig agentConfig)
    {
        if (StringUtils.isEmpty(agentConfig.getAgentName()))
        {
            return AjaxResult.error("智能体名称不能为空");
        }
        if (StringUtils.isEmpty(agentConfig.getAgentCode()))
        {
            return AjaxResult.error("智能体标识不能为空");
        }
        if (StringUtils.isEmpty(agentConfig.getModelName()))
        {
            return AjaxResult.error("模型名称不能为空");
        }
        if (StringUtils.isEmpty(agentConfig.getBaseUrl()))
        {
            return AjaxResult.error("基础URL不能为空");
        }
        String baseUrl = agentConfig.getBaseUrl().trim();
        if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://"))
        {
            return AjaxResult.error("基础URL必须以 http:// 或 https:// 开头");
        }
        agentConfig.setBaseUrl(baseUrl.replaceAll("/+$", ""));
        if (agentConfig.getContextWindow() != null && agentConfig.getContextWindow() <= 0)
        {
            return AjaxResult.error("上下文长度必须大于0");
        }
        if (agentConfig.getMaxTokens() != null && agentConfig.getMaxTokens() <= 0)
        {
            return AjaxResult.error("单次回复最大tokens必须大于0");
        }
        return null;
    }
}

package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.AgentConfig;
import com.ruoyi.system.mapper.AgentConfigMapper;
import com.ruoyi.system.service.IAgentConfigService;

@Service
public class AgentConfigServiceImpl implements IAgentConfigService
{
    @Autowired
    private AgentConfigMapper agentConfigMapper;

    @Override
    public List<AgentConfig> selectAgentConfigList(AgentConfig agentConfig)
    {
        List<AgentConfig> list = agentConfigMapper.selectAgentConfigList(agentConfig);
        for (AgentConfig item : list)
        {
            item.setApiKeyMasked(maskApiKey(item.getApiKey()));
            item.setApiKey(null);
        }
        return list;
    }

    @Override
    public AgentConfig selectAgentConfigById(Long agentId)
    {
        return agentConfigMapper.selectAgentConfigById(agentId);
    }

    @Override
    public AgentConfig selectDefaultAgentConfig()
    {
        return agentConfigMapper.selectDefaultAgentConfig();
    }

    @Override
    @Transactional
    public int insertAgentConfig(AgentConfig agentConfig)
    {
        if (agentConfig.getContextWindow() == null)
        {
            agentConfig.setContextWindow(32768);
        }
        if (agentConfig.getMaxTokens() == null)
        {
            agentConfig.setMaxTokens(1200);
        }
        if (StringUtils.isEmpty(agentConfig.getStatus()))
        {
            agentConfig.setStatus("0");
        }
        if (!"1".equals(agentConfig.getIsDefault()))
        {
            agentConfig.setIsDefault("0");
        }
        if ("1".equals(agentConfig.getIsDefault()) || agentConfigMapper.selectDefaultAgentConfig() == null)
        {
            agentConfigMapper.clearDefault();
            agentConfig.setIsDefault("1");
        }
        return agentConfigMapper.insertAgentConfig(agentConfig);
    }

    @Override
    @Transactional
    public int updateAgentConfig(AgentConfig agentConfig)
    {
        AgentConfig old = agentConfigMapper.selectAgentConfigById(agentConfig.getAgentId());
        if (old == null)
        {
            throw new ServiceException("智能体配置不存在");
        }
        // 页面不回显明文 Key；留空或提交掩码时沿用旧值
        if (StringUtils.isEmpty(agentConfig.getApiKey()) || agentConfig.getApiKey().contains("***"))
        {
            agentConfig.setApiKey(old.getApiKey());
        }
        if ("1".equals(agentConfig.getIsDefault()))
        {
            agentConfigMapper.clearDefault();
        }
        return agentConfigMapper.updateAgentConfig(agentConfig);
    }

    @Override
    @Transactional
    public int deleteAgentConfigByIds(Long[] agentIds)
    {
        boolean deletedDefault = false;
        for (Long agentId : agentIds)
        {
            AgentConfig old = agentConfigMapper.selectAgentConfigById(agentId);
            if (old != null && "1".equals(old.getIsDefault()))
            {
                deletedDefault = true;
            }
        }
        int rows = agentConfigMapper.deleteAgentConfigByIds(agentIds);
        if (deletedDefault)
        {
            AgentConfig next = agentConfigMapper.selectDefaultAgentConfig();
            if (next != null)
            {
                agentConfigMapper.clearDefault();
                agentConfigMapper.setDefault(next.getAgentId());
            }
        }
        return rows;
    }

    @Override
    @Transactional
    public int setDefault(Long agentId)
    {
        AgentConfig config = agentConfigMapper.selectAgentConfigById(agentId);
        if (config == null)
        {
            throw new ServiceException("智能体配置不存在");
        }
        agentConfigMapper.clearDefault();
        return agentConfigMapper.setDefault(agentId);
    }

    @Override
    public String maskApiKey(String apiKey)
    {
        if (StringUtils.isEmpty(apiKey))
        {
            return "";
        }
        String prefix = apiKey.startsWith("sk-") ? "sk-" : "";
        String tail = apiKey.length() > 4 ? apiKey.substring(apiKey.length() - 4) : "";
        return prefix + "**************" + tail;
    }
}

package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.AgentConfig;

public interface IAgentConfigService
{
    List<AgentConfig> selectAgentConfigList(AgentConfig agentConfig);

    AgentConfig selectAgentConfigById(Long agentId);

    AgentConfig selectDefaultAgentConfig();

    int insertAgentConfig(AgentConfig agentConfig);

    int updateAgentConfig(AgentConfig agentConfig);

    int deleteAgentConfigByIds(Long[] agentIds);

    int setDefault(Long agentId);

    /** 生成 sk-**************1167 形式的掩码 */
    String maskApiKey(String apiKey);
}

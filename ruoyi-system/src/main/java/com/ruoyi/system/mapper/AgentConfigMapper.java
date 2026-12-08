package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.AgentConfig;

public interface AgentConfigMapper
{
    AgentConfig selectAgentConfigById(Long agentId);

    /** 当前启用且被标记为默认的配置；没有默认时回退到最早启用的一条 */
    AgentConfig selectDefaultAgentConfig();

    List<AgentConfig> selectAgentConfigList(AgentConfig agentConfig);

    int insertAgentConfig(AgentConfig agentConfig);

    int updateAgentConfig(AgentConfig agentConfig);

    int deleteAgentConfigByIds(Long[] agentIds);

    int clearDefault();

    int setDefault(Long agentId);
}

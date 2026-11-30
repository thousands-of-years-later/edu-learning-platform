package com.ruoyi.web.controller.api;

import java.util.ArrayList;
import java.util.List;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.user.domain.AgentMemory;
import com.ruoyi.user.service.IAgentService;

/**
 * 长期记忆注入文本的统一口径：最多 20 条，单条截 200 字。
 *
 * /chat 与 /agent/act 共用，避免两个入口注入策略漂移。
 */
final class AgentMemorySupport
{
    static final int MAX_INJECT = 20;
    static final int CONTENT_MAX = 200;

    private AgentMemorySupport()
    {
    }

    static List<String> texts(IAgentService agentService, Long userId)
    {
        List<String> texts = new ArrayList<>();
        if (agentService == null || userId == null)
        {
            return texts;
        }
        List<AgentMemory> memories = agentService.listMemories(userId);
        for (int i = 0; i < memories.size() && i < MAX_INJECT; i++)
        {
            String content = memories.get(i).getContent();
            if (StringUtils.isEmpty(content))
            {
                continue;
            }
            texts.add(content.length() > CONTENT_MAX
                    ? content.substring(0, CONTENT_MAX) : content);
        }
        return texts;
    }
}

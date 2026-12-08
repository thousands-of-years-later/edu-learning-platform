package com.ruoyi.user.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.user.domain.AdConfig;

/**
 * 广告配置版本数据层。
 *
 * @author edu
 */
public interface AdConfigMapper
{
    AdConfig selectDraft();

    AdConfig selectPublished();

    AdConfig selectAdConfigById(Long configId);

    List<AdConfig> selectHistory();

    int insertAdConfig(AdConfig config);

    int updateDraft(AdConfig config);

    int archivePublished();

    int publish(@Param("configId") Long configId, @Param("publishBy") String publishBy);
}

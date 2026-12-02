package com.ruoyi.user.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.user.domain.UserFlow;

public interface UserFlowMapper
{
    int insertFlow(UserFlow flow);

    UserFlow selectByOrderUserBiz(@Param("orderId") Long orderId,
                                  @Param("userId") Long userId,
                                  @Param("bizType") String bizType);

    List<UserFlow> selectByUser(@Param("userId") Long userId);

    List<UserFlow> selectList(UserFlow query);
}

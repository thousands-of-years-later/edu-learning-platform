package com.ruoyi.user.mapper;

import org.apache.ibatis.annotations.Param;
import com.ruoyi.user.domain.UserAccount;

public interface UserAccountMapper
{
    UserAccount selectByUserForUpdate(@Param("userId") Long userId);

    UserAccount selectByUser(@Param("userId") Long userId);

    int insertAccount(@Param("userId") Long userId);

    int addIncome(@Param("userId") Long userId, @Param("amount") java.math.BigDecimal amount);
}

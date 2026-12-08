package com.ruoyi.web.mapper;

import java.util.Date;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.web.domain.PasswordResetCode;

/**
 * 忘记密码验证码 数据层
 *
 * @author edu
 */
public interface PasswordResetCodeMapper
{
    /**
     * 作废该手机号当前未使用的验证码
     *
     * @param phone 手机号
     * @return 影响行数
     */
    public int invalidateActive(@Param("phone") String phone);

    /**
     * 插入验证码
     *
     * @param code 验证码记录
     * @return 影响行数
     */
    public int insertCode(PasswordResetCode code);

    /**
     * 查询该手机号最新一条未使用且未过期的验证码
     *
     * @param phone 手机号
     * @return 验证码记录，没有时返回 null
     */
    public PasswordResetCode selectLatestActive(@Param("phone") String phone);

    /**
     * 输错次数 +1
     *
     * @param id 主键
     * @return 影响行数
     */
    public int incrementAttempts(@Param("id") Long id);

    /**
     * 标记为已使用
     *
     * 带 used = 0 条件，避免并发请求同时用同一个验证码重置两次。
     *
     * @param id 主键
     * @return 影响行数，0 表示已被其它请求使用
     */
    public int markUsed(@Param("id") Long id);

    /**
     * 统计某手机号在指定时间之后申请验证码的次数
     *
     * @param phone 手机号
     * @param since 起始时间
     * @return 次数
     */
    public int countRecent(@Param("phone") String phone, @Param("since") Date since);
}

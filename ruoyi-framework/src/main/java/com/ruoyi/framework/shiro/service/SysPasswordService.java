package com.ruoyi.framework.shiro.service;

import java.io.Serializable;
import org.apache.shiro.cache.Cache;
import org.apache.shiro.cache.CacheManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.ShiroConstants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.user.UserPasswordNotMatchException;
import com.ruoyi.common.exception.user.UserPasswordRetryLimitExceedException;
import com.ruoyi.common.utils.MessageUtils;
import com.ruoyi.common.utils.security.Md5Utils;
import com.ruoyi.framework.manager.AsyncManager;
import com.ruoyi.framework.manager.factory.AsyncFactory;
import jakarta.annotation.PostConstruct;

/**
 * 登录密码方法
 * 
 * @author ruoyi
 */
@Component
public class SysPasswordService
{
    @Autowired
    private CacheManager cacheManager;

    private Cache<Object, Object> loginRecordCache;

    @Value(value = "${user.password.maxRetryCount}")
    private String maxRetryCount;

    @PostConstruct
    public void init()
    {
        loginRecordCache = cacheManager.getCache(ShiroConstants.LOGIN_RECORD_CACHE);
    }

    public void validate(SysUser user, String password)
    {
        String loginName = user.getLoginName();

        LoginRecord record = (LoginRecord) loginRecordCache.get(loginName);
        if (record == null)
        {
            record = new LoginRecord();
            loginRecordCache.put(loginName, record);
        }

        // 同一账号的登录失败计数串行处理，避免并发请求把次数算少
        synchronized (record)
        {
            long now = System.currentTimeMillis();

            // 锁定期间不再校验密码，也不继续累加次数，避免用户不停尝试把锁定时间越拖越长
            if (record.getLockUntil() > now)
            {
                int remainingMinutes = remainingMinutes(record.getLockUntil(), now);
                recordLoginFail(loginName, record.getRetryCount(), remainingMinutes);
                throw new UserPasswordRetryLimitExceedException(record.getRetryCount(), remainingMinutes);
            }

            if (matches(user, password))
            {
                clearLoginRecordCache(loginName);
                return;
            }

            int retryCount = record.getRetryCount() + 1;
            record.setRetryCount(retryCount);

            int lockMinutes = resolveLockMinutes(retryCount);
            if (lockMinutes > 0)
            {
                record.setLockUntil(now + lockMinutes * 60_000L);
                loginRecordCache.put(loginName, record);
                recordLoginFail(loginName, retryCount, lockMinutes);
                throw new UserPasswordRetryLimitExceedException(retryCount, lockMinutes);
            }

            loginRecordCache.put(loginName, record);
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(loginName, Constants.LOGIN_FAIL,
                    MessageUtils.message("user.password.retry.limit.count", retryCount)));
            throw new UserPasswordNotMatchException();
        }
    }

    /**
     * 连续输错次数对应的锁定时长：
     * 5 次 -> 3 分钟；10 次 -> 5 分钟；15 次 -> 20 分钟；之后每 5 次 -> 60 分钟。
     * 首次阈值取 user.password.maxRetryCount（当前为 5），其余按它的倍数推导。
     */
    private int resolveLockMinutes(int retryCount)
    {
        int first = Math.max(1, Integer.valueOf(maxRetryCount).intValue());
        if (retryCount == first)
        {
            return 3;
        }
        if (retryCount == first * 2)
        {
            return 5;
        }
        if (retryCount == first * 3)
        {
            return 20;
        }
        if (retryCount > first * 3 && retryCount % first == 0)
        {
            return 60;
        }
        return 0;
    }

    private int remainingMinutes(long lockUntil, long now)
    {
        return (int) Math.max(1L, (lockUntil - now + 59_999L) / 60_000L);
    }

    private void recordLoginFail(String loginName, int retryCount, int lockMinutes)
    {
        AsyncManager.me().execute(AsyncFactory.recordLogininfor(loginName, Constants.LOGIN_FAIL,
                MessageUtils.message("user.password.retry.limit.exceed", retryCount, lockMinutes)));
    }

    public boolean matches(SysUser user, String newPassword)
    {
        return user.getPassword().equals(encryptPassword(user.getLoginName(), newPassword, user.getSalt()));
    }

    public void clearLoginRecordCache(String loginName)
    {
        loginRecordCache.remove(loginName);
    }

    public String encryptPassword(String loginName, String password, String salt)
    {
        return Md5Utils.hash(loginName + password + salt);
    }

    /**
     * 登录失败记录。
     *
     * retryCount 是连续输错次数，成功登录后整条记录会被删除；
     * lockUntil 是锁定截止时间（毫秒），锁定到期后次数仍然保留，
     * 这样第 6 次、第 7 次输错可以继续累加到 10 次、15 次，触发更长的锁定。
     */
    public static class LoginRecord implements Serializable
    {
        private static final long serialVersionUID = 1L;

        private int retryCount;

        private long lockUntil;

        public int getRetryCount()
        {
            return retryCount;
        }

        public void setRetryCount(int retryCount)
        {
            this.retryCount = retryCount;
        }

        public long getLockUntil()
        {
            return lockUntil;
        }

        public void setLockUntil(long lockUntil)
        {
            this.lockUntil = lockUntil;
        }
    }
}

package com.ruoyi.user.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/** 用户收益账户（卖课收入）。 */
public class UserAccount implements Serializable
{
    private static final long serialVersionUID = 1L;

    private Long userId;
    private BigDecimal balance;
    private BigDecimal totalIncome;
    private Date createTime;
    private Date updateTime;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public BigDecimal getTotalIncome() { return totalIncome; }
    public void setTotalIncome(BigDecimal totalIncome) { this.totalIncome = totalIncome; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
}

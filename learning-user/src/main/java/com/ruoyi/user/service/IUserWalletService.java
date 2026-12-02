package com.ruoyi.user.service;

import java.math.BigDecimal;
import java.util.List;
import com.ruoyi.user.domain.UserAccount;
import com.ruoyi.user.domain.UserFlow;

/** 用户收益账户 + 资金流水。 */
public interface IUserWalletService
{
    UserAccount account(Long userId);

    List<UserFlow> flows(Long userId);

    List<UserFlow> selectFlowList(UserFlow query);

    /**
     * 课程支付成功：买家支出流水 + 卖家收入流水 + 卖家账户余额。
     * 必须在订单支付事务内调用；同一订单重复调用不会重复记账。
     */
    void recordCoursePayment(Long buyerId, Long sellerId, Long orderId, Long courseId,
                             String courseName, BigDecimal amount, String paymentMethod);
}

package com.ruoyi.user.service.impl;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.user.domain.UserAccount;
import com.ruoyi.user.domain.UserFlow;
import com.ruoyi.user.mapper.UserAccountMapper;
import com.ruoyi.user.mapper.UserFlowMapper;
import com.ruoyi.user.service.IUserWalletService;
import com.ruoyi.user.utils.UserFlowNoUtils;

@Service
public class UserWalletServiceImpl implements IUserWalletService
{
    @Autowired
    private UserAccountMapper userAccountMapper;

    @Autowired
    private UserFlowMapper userFlowMapper;

    @Override
    public UserAccount account(Long userId)
    {
        UserAccount account = userAccountMapper.selectByUser(userId);
        if (account == null)
        {
            account = new UserAccount();
            account.setUserId(userId);
            account.setBalance(BigDecimal.ZERO);
            account.setTotalIncome(BigDecimal.ZERO);
        }
        return account;
    }

    @Override
    public List<UserFlow> flows(Long userId)
    {
        return userFlowMapper.selectByUser(userId);
    }

    @Override
    public List<UserFlow> selectFlowList(UserFlow query)
    {
        return userFlowMapper.selectList(query);
    }

    @Override
    @Transactional
    public void recordCoursePayment(Long buyerId, Long sellerId, Long orderId, Long courseId,
                                    String courseName, BigDecimal amount, String paymentMethod)
    {
        if (buyerId == null || sellerId == null || orderId == null || amount == null)
        {
            throw new ServiceException("课程支付流水参数不完整");
        }
        // 幂等：同一订单买家支出只记一次
        if (userFlowMapper.selectByOrderUserBiz(orderId, buyerId, UserFlow.BIZ_PURCHASE) != null)
        {
            return;
        }

        UserFlow purchase = new UserFlow();
        purchase.setFlowNo(UserFlowNoUtils.generate());
        purchase.setUserId(buyerId);
        purchase.setOrderId(orderId);
        purchase.setBizType(UserFlow.BIZ_PURCHASE);
        purchase.setDirection(UserFlow.DIRECTION_OUT);
        purchase.setAmount(amount);
        purchase.setCourseId(courseId);
        purchase.setCourseName(courseName);
        purchase.setCounterpartyUserId(sellerId);
        purchase.setPaymentMethod(paymentMethod);
        purchase.setStatus("SUCCESS");
        purchase.setRemark("购买课程：" + courseName);
        userFlowMapper.insertFlow(purchase);

        userAccountMapper.insertAccount(sellerId);
        UserAccount seller = userAccountMapper.selectByUserForUpdate(sellerId);
        if (seller == null)
        {
            throw new ServiceException("卖家账户不存在");
        }
        BigDecimal before = seller.getBalance() == null ? BigDecimal.ZERO : seller.getBalance();
        int updated = userAccountMapper.addIncome(sellerId, amount);
        if (updated == 0)
        {
            throw new ServiceException("卖家账户更新失败");
        }

        UserFlow income = new UserFlow();
        income.setFlowNo(UserFlowNoUtils.generate());
        income.setUserId(sellerId);
        income.setOrderId(orderId);
        income.setBizType(UserFlow.BIZ_INCOME);
        income.setDirection(UserFlow.DIRECTION_IN);
        income.setAmount(amount);
        income.setBalanceBefore(before);
        income.setBalanceAfter(before.add(amount));
        income.setCourseId(courseId);
        income.setCourseName(courseName);
        income.setCounterpartyUserId(buyerId);
        income.setPaymentMethod(paymentMethod);
        income.setStatus("SUCCESS");
        income.setRemark("课程收入：" + courseName);
        userFlowMapper.insertFlow(income);
    }
}

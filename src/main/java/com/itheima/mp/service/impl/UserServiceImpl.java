package com.itheima.mp.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.mp.domain.dto.PageDTO;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.itheima.mp.domain.po.Address;
import com.itheima.mp.domain.po.User;
import com.itheima.mp.domain.query.UserQuery;
import com.itheima.mp.domain.vo.AddressVO;
import com.itheima.mp.domain.vo.UserVO;
import com.itheima.mp.mapper.UserMapper;
import com.itheima.mp.service.IUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {
    @Override
    @Transactional
    public void deductBalance(Long id, Integer money) {
        //1.查询用户（有没有这个用户）用户1 14.30 用户2 14.31
        User user=getById(id);
        //2.判断用户状态
        if (user==null||user.getStatus().equals(2)){
            throw new RuntimeException("用户状态异常");
        }
        //3.判断用户余额 ,如果发现余额为0更改状态为2
        if (user.getBalance()<money){
            throw new RuntimeException("用户余额不足");
        }
        //4.扣减余额
        int remainBalance=user.getBalance()-money;
        lambdaUpdate()
                .set(User::getBalance,remainBalance)
                .set(remainBalance==0,User::getStatus,2)
                .eq(User::getId,id)
                .eq(User::getBalance,user.getBalance())
                .update();
    }

    @Override
    public List<User> queryUsers(UserQuery userQuery) {
        String username=userQuery.getName();
        Integer status=userQuery.getStatus();
        Integer minBalance=userQuery.getMinBalance();
        Integer maxBalance=userQuery.getMaxBalance();
        return lambdaQuery()
                .like(username!=null,User::getUsername,username)
                .eq(status!=null,User::getStatus,status)
                .ge(minBalance!=null,User::getBalance,minBalance)
                .le(maxBalance!=null,User::getBalance,maxBalance)
                .list();
    }

    @Override
    public UserVO queryUserAndAddressById(Long userId) {
        //1.查询用户
        User user=getById(userId);
        if (user==null){
            return null;
        }
        //2.查询收获地址
        List<Address> addresses= Db.lambdaQuery(Address.class)
                .eq(Address::getUserId,userId).list();
        //3.处理vo
        UserVO userVO= BeanUtil.copyProperties(user,UserVO.class);
        userVO.setAddresses(BeanUtil.copyToList(addresses, AddressVO.class));
        return userVO;
    }

    @Override
    public PageDTO<UserVO> queryUsersPage(UserQuery userQuery) {
        //1.构建查询条件
        //2.查询
        //3检验非空
        //4.数据转换
        //5.封装
//        Page<User> page=Page.of(userQuery.getPageNo(),userQuery.getPageSize());
//        String sortBy=userQuery.getSortBy();
//        Boolean isAsa=userQuery.getIsAsc();
//        if (sortBy!=null&&!"".equals(sortBy)){
//            OrderItem orderItem=Boolean.TRUE.equals(isAsa)
//                    ?OrderItem.asc(sortBy)
//                    : OrderItem.desc(sortBy);
//        }else {
//            page.addOrder(OrderItem.desc("update_time"));
//        }
        Page<User> page = userQuery.toMpPageDefaultSortByCreateTimeDesc();
        page(page);
//        List<User> records=page.getRecords();
//        if (records==null||records.size()<=0){
//            return null;
//        }
//        List<UserVO> list=BeanUtil.copyToList(records,UserVO.class);
//        PageDTO<UserVO> pageDTO=new PageDTO<>();
//        pageDTO.setTotal(page.getTotal());
//        pageDTO.setPages(page.getPages());
//        pageDTO.setRecords(list);
     //   return pageDTO;
        return PageDTO.of(page, UserVO.class);    }
//    @Override
//    public PageDTO<UserVO> queryUserPage(UserQuery query) {
//        Page<User> page=Page.of(query.getPageNo(),query.getPageSize());
//        String sortBy = query.getSortBy();
//        Boolean isAsc = query.getIsAsc();
//        if (query.getSortBy()!=null){
//            OrderItem orderItem = Boolean.TRUE.equals(isAsc)
//                    ? OrderItem.asc(sortBy)
//                    : OrderItem.desc(sortBy);
//            page.addOrder(orderItem);
//        }else {
//            page.addOrder(OrderItem.desc("update_time"));
//        }
//        page(page);
//        List<User> records=page.getRecords();
//        if (records==null||records.size()<=0){
//            return new PageDTO<>(page.getTotal(),page.getPages(), Collections.emptyList());
//        }
//        List<UserVO> list=BeanUtil.copyToList(records,UserVO.class);
//        return new PageDTO<UserVO>(page.getTotal(),page.getPages(),list);
//    }
//    @Override
//    public PageDTO<UserVO> queryUserPage(UserQuery query) {
//        Page<User> page=Page.of(query.getPageNo(),query.getPageSize());
//        String sortBy = query.getSortBy();
//        Boolean isAsc = query.getIsAsc();
//        if (query.getSortBy()!=null){
//            OrderItem orderItem = Boolean.TRUE.equals(isAsc)
//                    ? OrderItem.asc(sortBy)
//                    : OrderItem.desc(sortBy);
//            page.addOrder(orderItem);
//        }else {
//            page.addOrder(OrderItem.desc("update_time"));
//        }
//        page(page);
//        List<User> records=page.getRecords();
//        if (records==null||records.size()<=0){
//
//          s.emptyList());
//        }
//        List<UserVO> list=BeanUtil.copyToList(records,UserVO.class);
//        return new PageDTO<UserVO>(page.getTotal(),page.getPages(),list);
//    }
}

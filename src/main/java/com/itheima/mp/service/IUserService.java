package com.itheima.mp.service;

import com.itheima.mp.domain.dto.PageDTO;
import com.baomidou.mybatisplus.extension.service.IService;
import com.itheima.mp.domain.po.User;
import com.itheima.mp.domain.query.UserQuery;
import com.itheima.mp.domain.vo.UserVO;

import java.util.List;

public interface IUserService extends IService<User> {

    void deductBalance(Long id, Integer money);

    List<User> queryUsers(UserQuery userQuery);

    UserVO queryUserAndAddressById(Long userId);

    PageDTO<UserVO> queryUsersPage(UserQuery userQuery);

//    PageDTO<UserVO> queryUserPage(UserQuery query);
}
